
set -Eeuo pipefail

IMAGE="${1:?Falta la imagen Docker}"
NAME="vetcare360-backend"
BACKUP="${NAME}-previous"
ENV_FILE="/home/ec2-user/vetcare360-deploy/.env"

echo "Iniciando despliegue de VetCare360"

test -s "$ENV_FILE"

if [[ "$(stat -c '%a' "$ENV_FILE")" != "600" ]]; then
    echo "ERROR: permisos incorrectos del archivo .env"
    exit 1
fi

for key in PORT AWS_REGION DB_URL DB_USERNAME DB_PASSWORD \
    COGNITO_ISSUER_URI COGNITO_CLIENT_ID CORS_ALLOWED_ORIGINS \
    API_GATEWAY_SECRET SNS_TOPIC_ARN; do
    if ! grep -q "^${key}=." "$ENV_FILE"; then
        echo "ERROR: variable requerida ausente: $key"
        exit 1
    fi
done

echo "Obteniendo IP privada de EC2 mediante IMDSv2"

IMDS_TOKEN=$(curl -fsS --max-time 5 \
    -X PUT "http://169.254.169.254/latest/api/token" \
    -H "X-aws-ec2-metadata-token-ttl-seconds: 60")

PRIVATE_IP=$(curl -fsS --max-time 5 \
    -H "X-aws-ec2-metadata-token: $IMDS_TOKEN" \
    "http://169.254.169.254/latest/meta-data/local-ipv4")

unset IMDS_TOKEN

if [[ ! "$PRIVATE_IP" =~ ^([0-9]{1,3}\.){3}[0-9]{1,3}$ ]]; then
    echo "ERROR: IP privada invalida"
    exit 1
fi

echo "IP privada de EC2: $PRIVATE_IP"

echo "Descargando imagen: $IMAGE"
docker pull "$IMAGE"

if docker container inspect "$BACKUP" >/dev/null 2>&1; then
    echo "ERROR: existe un respaldo pendiente de revisar"
    exit 1
fi

HAS_BACKUP=false

rollback() {
    trap - ERR
    echo "ERROR: despliegue fallido"

    docker rm -f "$NAME" >/dev/null 2>&1 || true

    if [[ "$HAS_BACKUP" == "true" ]]; then
        docker rename "$BACKUP" "$NAME"
        docker start "$NAME"
        echo "Contenedor anterior restaurado"
    else
        echo "No existe una version anterior"
    fi

    exit 1
}

if docker container inspect "$NAME" >/dev/null 2>&1; then
    docker rename "$NAME" "$BACKUP"

    if ! docker stop "$BACKUP"; then
        docker rename "$BACKUP" "$NAME"
        exit 1
    fi

    HAS_BACKUP=true
fi

trap rollback ERR

docker run -d \
    --name "$NAME" \
    --restart unless-stopped \
    --memory 640m \
    --memory-swap 1024m \
    --log-driver json-file \
    --log-opt max-size=10m \
    --log-opt max-file=3 \
    --env-file "$ENV_FILE" \
    -p 127.0.0.1:80:8080 \
    -p "${PRIVATE_IP}:80:8080" \
    "$IMAGE"

echo "Esperando inicio de Spring Boot"

check_health() {
    local url="$1"

    curl -fsS --max-time 5 "$url" \
        | grep -Eq '"status"[[:space:]]*:[[:space:]]*"UP"'
}

HEALTHY=false

for attempt in $(seq 1 40); do
    if check_health "http://127.0.0.1/api/health" \
        && check_health "http://${PRIVATE_IP}/api/health"; then
        HEALTHY=true
        break
    fi

    echo "Health Check: intento $attempt/40"
    sleep 5
done

if [[ "$HEALTHY" != "true" ]]; then
    rollback
fi

trap - ERR

if [[ "$HAS_BACKUP" == "true" ]]; then
    docker rm "$BACKUP"
fi

echo "Health Check local exitoso"
echo "Health Check privado exitoso"

docker ps --filter "name=^/${NAME}$" \
    --format "table {{.Names}}\t{{.Status}}\t{{.Ports}}"

echo "DESPLIEGUE EXITOSO"
