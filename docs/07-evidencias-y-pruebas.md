# 07. Evidencias y pruebas — VetCare360

**Asignatura:** Desarrollo Cloud Native I — Duoc UC  
**Evaluación:** Entrega final  
**Fecha de referencia:** 2 de diciembre de 2026

## 1. Propósito y metodología

Este documento consolida las verificaciones realizadas durante el desarrollo y despliegue de VetCare360. Se distinguen pruebas automatizadas, consultas técnicas y pruebas manuales reportadas por el equipo. Los resultados son históricos y no constituyen una nueva ejecución ni una certificación de disponibilidad permanente.

## 2. Versiones verificadas

| Repositorio | Commit funcional | Evidencia de despliegue |
|---|---|---|
| vetcare360-frontend | `faa5d11` | Vercel: Ready, Production |
| vetcare360-backend | `63a928e` | GitHub Actions #40 exitoso |
| vetcare360-lambdas | `bbfa4e3` | GitHub Actions #3 exitoso |
| vetcare360-consumers | `10cf4ee` | GitHub Actions #5 exitoso |

Los commits corresponden a las versiones funcionales anteriores a la incorporación de documentación.

## 3. Pruebas automatizadas

| Componente | Verificación | Resultado |
|---|---|---|
| Frontend | `npm test -- --run` | 14 pruebas aprobadas en 5 archivos |
| Frontend | `npm run build` | Compilación exitosa |
| Consumers | `npm test` | 10 pruebas aprobadas |
| Consumers | `node --check` | Sintaxis de módulos modificados correcta |
| Backend | CI #32 | 73 pruebas, 0 fallos, 0 omitidas |
| Backend | Pruebas nuevas de gestión clínica | 22 aprobadas en la ejecución reportada |

El total de pruebas del último pipeline del backend no fue registrado. Una ejecución local anterior presentó tres fallos asociados a la falta de conexión con la base de datos local; no se contabiliza como ejecución completamente exitosa.

## 4. Autenticación y autorización

| Escenario | Resultado observado |
|---|---|
| Solicitud protegida sin token | HTTP 401 |
| Cliente consulta productos | HTTP 200 |
| Cliente inicia compra | HTTP 202 |
| Personal intenta realizar compra | HTTP 403 |
| Cliente intenta modificar inventario | HTTP 403 |
| Administrador crea, modifica y elimina producto | HTTP 201, 200 y 204 |
| Veterinario crea y modifica producto | Operaciones exitosas |
| Veterinario intenta eliminar producto | HTTP 403 |
| Cliente consulta compra de otro cliente | HTTP 404 |
| Cliente consulta compra propia | HTTP 200 |

Se registraron dos matrices de 12 verificaciones exitosas: acceso a endpoints y permisos CRUD de productos. No se probó exhaustivamente cada combinación posible de roles y recursos.

## 5. Gestión clínica y perfil

| Perfil | Pruebas manuales reportadas |
|---|---:|
| Administrador | 6/6 |
| Veterinario | 10/10 |
| Cliente | 9/9 |
| Total | 25/25 |

Se verificaron operaciones de registro y edición de mascotas, creación y cambios de estado de citas, acceso limitado por propietario y restricciones de eliminación. La eliminación de una mascota con citas asociadas devolvió HTTP 409, coherente con la integridad referencial.

Durante el desarrollo se corrigió una restricción SQL que impedía finalizar citas. También se reportó un HTTP 400 transitorio en la interfaz del veterinario; posteriormente el usuario confirmó que pudo continuar, pero no se identificó su causa raíz.

Se comprobó el acceso al perfil de los tres roles y el funcionamiento reportado del cambio de contraseña mediante Cognito. No se acredita una prueba completa de verificación telefónica ni de persistencia de todos los atributos del perfil.

## 6. Compras y pagos simulados

### Caso CP-01: compra de varios productos

- Compra: `d4a60bdc-ab1e-42dd-b245-ca04290c108b`.
- Total: $55.000 CLP.
- Estado final: PAGADA.
- Persistencia: tres detalles, un pago aprobado, una boleta y tres eventos publicados.
- Stock observado: alimento gato 8 → 7; alimento perro 10 → 9; snacks 15 → 10.
- Duración observada aproximada: 7 segundos.

### Caso CP-02: compra con Lambdas de inventario y pago

- Compra: `d9e87967-d2ca-4660-9430-d7aa254578b6`.
- Producto: Comedero de acero inoxidable 750 ml, cantidad 1.
- Total: $7.500 CLP.
- Estado final: PAGADA.
- Pago: SIMULADO, aprobado.
- Supabase: compra, detalle, pago, boleta y tres eventos Outbox publicados.
- DynamoDB: tres eventos correspondientes a la compra.
- Duración aproximada desde creación hasta pago: 5,98 segundos.

| Evento | Identificador | Estado |
|---|---|---|
| compra.creada | `6327416f-64d7-4745-a97f-2e3788d872a8` | PENDIENTE |
| compra.validada | `ba4d00d8-86be-4d59-a915-8307166c46e4` | VALIDADA |
| compra.pagada | `ae43ddd5-3ccb-4987-bf88-1584c56cd136` | PAGADA |

Los tres eventos se observaron publicados con un intento y sin error registrado. El stock final observado fue 13; no se dispone de una medición inmediatamente anterior para atribuir de forma independiente esa diferencia a esta compra.

### Caso CP-03: idempotencia

En una prueba anterior, repetir la solicitud con el mismo identificador y contenido devolvió HTTP 202 sin una nueva compra; modificar la cantidad manteniendo el identificador devolvió HTTP 409. Las invocaciones posteriores de las Lambdas sobre una compra ya pagada devolvieron éxito con indicador de duplicado. Esto acredita los escenarios probados, no una garantía general de procesamiento exactamente una vez.

## 7. Kafka, Outbox y DynamoDB

| Indicador | Observación |
|---|---|
| Brokers activos | 1 |
| Tópico de negocio | compras |
| Particiones del tópico | 3 |
| Mensajes observados | 37 |
| Grupos de consumidores | 3 |
| Lag | 0 en las nueve combinaciones grupo/partición revisadas |
| Particiones fuera de sincronización | 0 |
| Tabla NoSQL | vetcare360-logs |
| Clave de partición | event_id |

Kafka UI permitió visualizar el estado del clúster y los mensajes. La consulta CLI de grupos confirmó el lag. Los 37 mensajes incluyen eventos de prueba y no equivalen a 37 compras únicas.

La consulta de DynamoDB para CP-02 devolvió los tres eventos esperados, con origen kafka-consumer y simulación habilitada. Outbox conserva los eventos de compra pendientes de publicación; las operaciones de inventario y pago se ejecutan mediante funciones SQL invocadas desde Lambda.

## 8. Informes y notificaciones

Se verificó la cadena Spring Boot → SNS → dos colas SQS → Lambdas de registro y notificación. La primera persiste informes en Supabase; la segunda registra el resultado de notificación y utiliza servicios externos de avisos y correo.

| Operación de inventario | Informe SQL | Estado correo | Intentos correo |
|---|---:|---|---:|
| Alta de Cepillo para mascotas | 17 | enviado | 1 |
| Edición de Cepillo para mascotas | 18 | enviado | 1 |
| Eliminación de Cepillo para mascotas | 19 | enviado | 1 |

CloudWatch registró respuestas HTTP 201 del servicio de avisos y aceptación de los correos por Resend. El usuario confirmó recepción de los tres mensajes. No se acredita entrega a destinatarios arbitrarios: el remitente de prueba tiene restricciones. Se observaron mensajes en las DLQ, pero su contenido no fue confirmado; no se afirma una prueba completa de recuperación de errores.

## 9. Frontend y API Gateway

La búsqueda estática en `src` mostró que `src/services/api.ts` construye las solicitudes de negocio mediante `VITE_API_URL`. Las llamadas directas de `Perfil.tsx` corresponden a operaciones de identidad de Cognito. No se observaron llamadas directas a EC2 o Supabase en dicha búsqueda.

La URL de API Gateway fue confirmada por el usuario durante la revisión de configuración. No se encontraron archivos `.env*` en la copia local revisada; la configuración de producción debe conservarse en Vercel. Se verificó manualmente la navegación de producción y la consulta del historial de compras.

## 10. CI/CD e infraestructura

- Backend: compilación, pruebas, construcción de imagen y despliegue a EC2 mediante GitHub Actions.
- Frontend: despliegue de producción en Vercel.
- Lambdas: pipeline de despliegue de las cinco funciones.
- Consumers: validación de sintaxis, pruebas, construcción Docker y despliegue en EC2 mediante SSM.
- Kafka UI: acceso verificado mediante túnel SSM.
- Consumers: cuatro contenedores observados en ejecución (tres consumidores y publicador Outbox).

## 11. Índice de evidencias para adjuntar

Los siguientes elementos deben conservarse como capturas o exportaciones sanitizadas de las pruebas anteriores. Las capturas disponibles se encuentran enlazadas en la sección 13.

| ID | Evidencia | Fuente |
|---|---|---|
| EV-01 | Producción Ready y commit faa5d11 | Vercel |
| EV-02 | Ejecuciones exitosas #40, #3 y #5 | GitHub Actions |
| EV-03 | Resultados de pruebas automatizadas | Terminal / CI |
| EV-04 | Historial y compra PAGADA | Frontend |
| EV-05 | Compra, detalles, pago, boleta y Outbox | Supabase |
| EV-06 | Tópico, particiones y grupos | Kafka UI / CLI |
| EV-07 | Tres eventos de CP-02 | DynamoDB |
| EV-08 | Procesamiento de inventario y pago | CloudWatch |
| EV-09 | Informes 17–19 y correos recibidos | Supabase / correo |
| EV-10 | Roles y configuración de rutas | Cognito / API Gateway |

No incluir tokens, contraseñas, claves privadas, credenciales temporales ni información personal innecesaria.

## 12. Limitaciones y conclusión

Las pruebas acreditan los flujos funcionales observados en el entorno académico. Los pagos no representan transacciones financieras reales. Kafka dispone de un único broker, sin alta disponibilidad. La comunicación Gateway–EC2 utiliza HTTP en la configuración revisada. No se realizaron pruebas exhaustivas de carga, recuperación ante desastres, concurrencia ni auditoría integral de seguridad. La publicación de informes tras cambios de inventario no cuenta con el mismo Outbox persistente de las compras.

La disponibilidad de los servicios depende del laboratorio AWS y de la configuración vigente. Los resultados respaldan la integración funcional de los componentes, pero no permiten garantizar una calificación específica ni afirmar que todos los escenarios posibles fueron probados.

## 13. Capturas adjuntas

### EV-01-vercel

- [01-despliegue-vercel](evidencias/EV-01-vercel/01-despliegue-vercel.png)

### EV-02-github-actions

- [02-backend](evidencias/EV-02-github-actions/02-backend.png)
- [02-consumers](evidencias/EV-02-github-actions/02-consumers.png)
- [02-lambdas](evidencias/EV-02-github-actions/02-lambdas.png)

### EV-03-tests

- [03-tests-backend](evidencias/EV-03-tests/03-tests-backend.png)
- [03-tests-consumers](evidencias/EV-03-tests/03-tests-consumers.png)
- [03-tests-frontend](evidencias/EV-03-tests/03-tests-frontend.png)

### EV-04-compras-frontend

- [04-historial-compras](evidencias/EV-04-compras-frontend/04-historial-compras.png)

### EV-05-supabase

- [05-outbox](evidencias/EV-05-supabase/05-outbox.png)

### EV-06-kafka

- [06-kafka-cluster](evidencias/EV-06-kafka/06-kafka-cluster.png)
- [06-kafka-consumers](evidencias/EV-06-kafka/06-kafka-consumers.png)
- [06-kafka-topic](evidencias/EV-06-kafka/06-kafka-topic.png)

### EV-07-dynamodb

- [07-eventos](evidencias/EV-07-dynamodb/07-eventos.png)

### EV-08-cloudwatch

- [08-inventario](evidencias/EV-08-cloudwatch/08-inventario.png)
- [08-procesar-pago](evidencias/EV-08-cloudwatch/08-procesar-pago.png)

### EV-09-notificaciones

- [09-producto-actualizado](evidencias/EV-09-notificaciones/09-producto-actualizado.png)
- [09-producto-creado](evidencias/EV-09-notificaciones/09-producto-creado.png)
- [09-producto-eliminado](evidencias/EV-09-notificaciones/09-producto-eliminado.png)

### EV-10-seguridad

- [10-api-authorization](evidencias/EV-10-seguridad/10-api-authorization.png)
- [10-api-cors](evidencias/EV-10-seguridad/10-api-cors.png)
- [10-api-routes](evidencias/EV-10-seguridad/10-api-routes.png)
- [10-cognito-grupos](evidencias/EV-10-seguridad/10-cognito-grupos.png)


## 14. Validación del patrón BFF

Fecha: 2 de diciembre de 2026.

### Despliegue

- Backend: commit 2d8eaaf.
- GitHub Actions #41: exitoso.
- Duración del pipeline: 2 minutos y 16 segundos.
- Frontend desplegado en Vercel.
- Endpoint: GET /api/bff/cliente/dashboard.
- Resultado en producción: HTTP 200 OK.

### Pruebas automatizadas

| Verificación | Resultado |
|---|---|
| Pruebas específicas del BFF | 9 aprobadas |
| Pruebas frontend | 14 aprobadas |
| Compilación backend | Exitosa |
| Compilación frontend | Exitosa |
| npm audit | 0 vulnerabilidades detectadas |

React Router fue actualizado de 7.18.4 a 7.18.7.

### Aislamiento entre clientes

| Indicador | Cliente 1 | Cliente 2 |
|---|---:|---:|
| Mascotas | 5 | 1 |
| Citas | 9 | 1 |
| Compras | 9 | 1 |
| Compras pagadas | 7 | 1 |
| HTTP | 200 | 200 |

Ambos clientes visualizaron sus propios registros.

Los perfiles Admin y Veterinario no muestran la opción Mi resumen. Las restricciones del endpoint también fueron verificadas mediante pruebas automatizadas.

### Rendimiento observado

- Tiempo de respuesta: 451 ms.
- Tamaño transferido: 7,0 kB.
- Fuente: Chrome DevTools.
- Productos y compras también respondieron HTTP 200.

Esta medición corresponde a una solicitud individual, no a una prueba de carga.

### Incidente de infraestructura

Se detectó un error HTTP 503 debido al cambio de IP pública de EC2.

Se actualizaron las dos integraciones existentes de API Gateway y se recuperó la comunicación con el backend.

El endpoint de salud respondió HTTP 200 con estado UP.

No fue necesario crear recursos adicionales en AWS.

### Evidencias visuales del BFF (EV-11)

| Evidencia | Archivo |
|---|---|
| GitHub Actions #41 exitoso | [Ver captura](evidencias/EV-11-bff/11-bff-cicd.png) |
| Resumen personalizado del cliente | [Ver captura](evidencias/EV-11-bff/11-bff-dashboard.png) |
| Endpoint BFF HTTP 200 | [Ver captura](evidencias/EV-11-bff/11-bff-network.png) |
