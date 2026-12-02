# VetCare360 — Backend

API REST para una plataforma académica de gestión veterinaria y venta de productos, desarrollada para Desarrollo Cloud Native I, Duoc UC.

## Descripción

El backend centraliza la lógica de negocio, controla los permisos de acceso, persiste información en PostgreSQL y coordina procesos asíncronos. El frontend consume la API mediante Amazon API Gateway. Los pagos son simulados y no involucran dinero real.

## Tecnologías

| Tecnología | Uso |
|---|---|
| Java 21, Spring Boot, Gradle | Desarrollo y compilación de la API REST |
| Spring Security, JWT, Amazon Cognito | Autenticación y autorización |
| Spring Data JPA, PostgreSQL (Supabase) | Persistencia relacional |
| Amazon EC2, Docker | Ejecución del backend |
| Amazon API Gateway | Entrada HTTP de la API |
| Amazon SNS, SQS y Lambda | Procesamiento de informes y notificaciones |
| Apache Kafka, Node.js | Procesamiento asíncrono de compras mediante servicios externos |
| DynamoDB | Registro de eventos mediante Lambda |
| GitHub Actions | Integración y despliegue continuos |

## Arquitectura

![C4 nivel 2 — Arquitectura general](docs/diagramas/C2-arquitectura-general.svg)

El frontend React se aloja en Vercel y utiliza Cognito para la identidad. API Gateway valida el JWT y reenvía las solicitudes al backend. Spring Security aplica restricciones adicionales por rol y los servicios controlan la propiedad de los datos.

Las compras se registran junto con sus eventos en Supabase mediante Transactional Outbox. Un publicador externo envía los eventos al tópico `compras` de Kafka. Tres grupos independientes procesan validación, pago y registro de eventos mediante funciones Lambda. El backend no publica directamente en Kafka.

Los cambios de inventario generan eventos SNS después de confirmar la transacción. Dos colas SQS distribuyen los informes a las funciones de registro y notificación, que utilizan Supabase y servicios externos de notificación y correo (Resend).

## Componentes del backend

![C4 nivel 3 — Backend](docs/diagramas/C3-backend.svg)

| Módulo | Responsabilidad |
|---|---|
| `products` | Catálogo, inventario y publicación de notificaciones |
| `mascotas` | Registro y administración de mascotas |
| `citas` | Gestión de citas y sus estados |
| `compras` | Compras, detalles, historial y eventos Outbox |
| `usuarios` | Consulta de usuarios de Cognito |
| `perfil` | Consulta y actualización del perfil personal |
| `bff` | Agrupación de mascotas, citas y compras para el resumen del cliente |
| `informes` | Solicitud de informes mediante SNS |
| `SecurityConfig` | Validación JWT y reglas de acceso |
| `HealthController` | Comprobación de disponibilidad |

## Perfiles de acceso

- **Admin:** consulta de usuarios, gestión clínica y administración de productos.
- **Veterinario:** gestión clínica, consulta de clientes y creación o edición de productos.
- **Cliente:** gestión de sus propias mascotas y citas, consulta de productos, compras e historial personal.

Todos los perfiles pueden gestionar su propio perfil. Las restricciones específicas se detallan en la [matriz de roles y permisos](docs/04-roles-y-permisos.md).

## Endpoints representativos

| Ruta | Finalidad |
|---|---|
| `GET /api/health` | Estado del servicio, acceso público |
| `/api/mascotas` | Gestión de mascotas según rol y propietario |
| `/api/citas` | Gestión de citas según rol y propietario |
| `/api/compras` | Operaciones de compra e historial del cliente |
| `/api/perfil` | Consulta y actualización del perfil |
| `GET /api/bff/cliente/dashboard` | Resumen personalizado, exclusivo del rol Cliente |
| `/api/admin/usuarios` | Consulta administrativa de usuarios |
| `/api/veterinario/clientes` | Consulta de clientes por personal autorizado |
| `POST /api/informes/generar` | Generación de informe; requiere autorización y `X-API-SECRET` |

Las rutas de negocio están protegidas. Esta tabla es un resumen, no un contrato exhaustivo de la API.

## Ejecución local

Requisitos: JDK 21, acceso a una base PostgreSQL con el esquema del proyecto y configuración autorizada de Cognito y AWS. El Gradle Wrapper está incluido en el repositorio.

```bash
./gradlew clean build
./gradlew bootRun
```

En Windows PowerShell:

```powershell
.\gradlew.bat clean build
.\gradlew.bat bootRun
```

Variables de entorno utilizadas en el despliegue:

| Variable | Descripción |
|---|---|
| `PORT` | Puerto de la aplicación (8080) |
| `DB_URL` | URL JDBC de PostgreSQL |
| `DB_USERNAME` | Usuario de base de datos |
| `DB_PASSWORD` | Contraseña de base de datos |
| `AWS_REGION` | Región AWS |
| `SNS_TOPIC_ARN` | ARN del tópico de informes |
| `API_GATEWAY_SECRET` | Secreto de validación de informes |
| `COGNITO_ISSUER_URI` | Emisor de los tokens Cognito |
| `COGNITO_CLIENT_ID` | Identificador del cliente Cognito |
| `CORS_ALLOWED_ORIGINS` | Orígenes autorizados |

Configurar los valores en el entorno local o en el sistema de secretos del despliegue. No publicar contraseñas, tokens ni claves AWS en Git. La ejecución de pruebas de integración requiere una base de datos de pruebas disponible.

Comprobación local:

```bash
curl -i http://localhost:8080/api/health
```

## Despliegue y CI/CD

GitHub Actions compila el proyecto, ejecuta pruebas con PostgreSQL, construye la imagen Docker y publica el artefacto en GitHub Container Registry. El despliegue en EC2 utiliza AWS Systems Manager y comprueba el estado del servicio, con mecanismo de recuperación ante fallos.

- [Aplicación web](https://vetcare360-frontend-zeta.vercel.app)
- [Health check mediante API Gateway](https://efbioakfzb.execute-api.us-east-1.amazonaws.com/api/health)
- [GitHub Actions del backend](https://github.com/Ka0tick666/vetcare360-backend/actions)

La disponibilidad depende del estado del laboratorio AWS Academy y de su configuración vigente.

## Validación

En las pruebas previas se verificaron compras simuladas, persistencia de pagos y boletas, publicación de eventos, registro en DynamoDB, permisos por rol y notificaciones automáticas de inventario. La última versión funcional del backend documentada corresponde al commit `2d8eaaf`, con ejecución de GitHub Actions #41 exitosa. Estos resultados son históricos y no implican una nueva ejecución al actualizar este README.

## Documentación del proyecto

| Documento | Enlace |
|---|---|
| 01 — Contexto y problemática | [Consultar](docs/01-contexto-y-problematica.md) |
| 02 — Requerimientos | [Consultar](docs/02-requerimientos.md) |
| 03 — Historias de usuario y casos de uso | [Consultar](docs/03-historias-de-usuario.md) |
| 04 — Roles y permisos | [Consultar](docs/04-roles-y-permisos.md) |
| 05 — Flujos de aplicación | [Consultar](docs/05-flujos-de-aplicacion.md) |
| 06 — Arquitectura | [Consultar](docs/06-arquitectura.md) |
| 07 — Evidencias y pruebas | [Consultar](docs/07-evidencias-y-pruebas.md) |
| C4 nivel 2 | [Arquitectura general](docs/diagramas/C2-arquitectura-general.svg) |
| C4 nivel 3 | [Backend](docs/diagramas/C3-backend.svg) |

## Repositorios relacionados

- [Frontend](https://github.com/Ka0tick666/vetcare360-frontend)
- [Lambdas](https://github.com/Ka0tick666/vetcare360-lambdas)
- [Consumers](https://github.com/Ka0tick666/vetcare360-consumers)

## Limitaciones

El sistema es un prototipo académico. Los pagos son simulados, Kafka utiliza un único broker y no se garantiza alta disponibilidad ni entrega exactamente una vez. La integración Gateway–EC2 utiliza HTTP; se recomienda TLS para un entorno productivo real. La publicación de notificaciones de inventario no dispone de un Outbox persistente equivalente al de compras. No se han acreditado pruebas exhaustivas de carga ni una auditoría integral de seguridad.
