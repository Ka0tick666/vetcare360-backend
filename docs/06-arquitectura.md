# 06. Arquitectura de VetCare360

**Asignatura:** Desarrollo Cloud Native I — DSY1107  
**Proyecto:** VetCare360 — Evaluación final

## 1. Propósito

VetCare360 integra gestión veterinaria, inventario y compras simuladas en una aplicación web. La arquitectura combina solicitudes REST síncronas con procesamiento asíncrono de eventos. Se trata de una implementación académica desplegada en servicios cloud, no de una plataforma clínica certificada para producción comercial.

## 2. Repositorios y responsabilidades

| Repositorio | Responsabilidad | Tecnología | Commit funcional de referencia |
|---|---|---|---|
| [Frontend](https://github.com/Ka0tick666/vetcare360-frontend) | Interfaz, sesión, gestión clínica, catálogo e historial | React, TypeScript, Vite | `faa5d11` |
| [Backend](https://github.com/Ka0tick666/vetcare360-backend) | API REST, autorización y reglas de negocio | Java 21, Spring Boot | `2d8eaaf` |
| [Lambdas](https://github.com/Ka0tick666/vetcare360-lambdas) | Informes, inventario, pagos y registro de eventos | Node.js, AWS Lambda | `bbfa4e3` |
| [Consumers](https://github.com/Ka0tick666/vetcare360-consumers) | Publicación Outbox y consumo Kafka | Node.js, KafkaJS, Docker Compose | `10cf4ee` |

Los commits identifican las versiones funcionales verificadas antes de incorporar documentación; no representan necesariamente el último commit futuro.

## 3. Vista de contenedores (C4 nivel 2)

```mermaid
flowchart LR
 U[Administrador / Veterinario / Cliente] --> F[React - Vercel]
 F -->|Autenticación y cuenta HTTPS| C[Amazon Cognito]
 F -->|REST HTTPS + JWT| G[API Gateway]
 C -.->|Emisor JWT| G
 G -->|HTTP + JWT| B[Spring Boot + BFF - EC2]
 C -.->|Validación JWT| B
 B -->|Consulta de usuarios y atributos| C
 B -->|JDBC PostgreSQL TLS| S[(Supabase)]
 B --> N[SNS informes]
 N --> Q1[SQS registro]
 N --> Q2[SQS notificación]
 Q1 --> L1[Lambda registro]
 Q2 --> L2[Lambda notificación]
 Q1 -.-> D1[DLQ registro]
 Q2 -.-> D2[DLQ notificación]
 L1 --> S
 L2 --> S
 L2 --> R[Resend]
 L2 --> X[API externa de avisos]
 S --> O[Publicador Outbox - EC2]
 O --> K[Kafka - compras]
 UI[Kafka UI] --> K
 K --> V[Consumer validación]
 K --> P[Consumer pagos]
 K --> A[Consumer logs]
 V --> L3[Lambda inventario]
 P --> L4[Lambda procesar pago]
 A --> L5[Lambda logs]
 L3 --> S
 L4 --> S
 L5 --> DB[(DynamoDB)]
```

El diagrama representa relaciones lógicas, no una topología de red exhaustiva. Los cuatro procesos Node.js y Kafka se ejecutan en la instancia EC2 destinada a mensajería. El backend utiliza una instancia EC2 independiente. El diagrama SVG definitivo y los C3 se encuentran en los repositorios correspondientes.

## 4. Capa de presentación e identidad

React permite organizar las vistas en componentes reutilizables y presentar funcionalidades según el perfil autenticado. Vite genera los archivos estáticos desplegados en Vercel. La variable `VITE_API_URL` apunta a API Gateway; el módulo `src/services/api.ts` centraliza las peticiones de negocio. Las llamadas directas a Cognito para verificar atributos y cambiar contraseña son operaciones de identidad, no accesos directos a la API de negocio.

Cognito administra el inicio de sesión y los grupos Admin, Veterinario y Cliente. API Gateway valida JWT en las rutas protegidas y reenvía el token al backend. Spring Security valida el token y aplica permisos por rol. Los servicios de negocio restringen además el acceso a recursos propios del cliente. La interfaz no constituye por sí sola una barrera de seguridad.

API Gateway configura CORS para el frontend autorizado y mantiene una ruta pública de salud. CORS es una política del navegador, no un mecanismo de autenticación.

## 5. Backend y persistencia relacional

Spring Boot concentra las reglas de negocio y expone recursos REST. La separación entre controladores, servicios, repositorios, entidades y DTO permite distinguir transporte, lógica y persistencia. La configuración de seguridad se aplica transversalmente. Las integraciones con Cognito y SNS conectan la API con servicios administrados.

Supabase proporciona PostgreSQL como almacenamiento relacional. Entre las tablas utilizadas se encuentran `products`, `mascotas`, `citas`, `usuarios`, `compras`, `compra_detalles`, `pagos`, `boletas`, `compra_eventos_outbox`, `informes` y `notificaciones_informes`. Las compras y sus detalles mantienen relaciones y restricciones de integridad; las funciones SQL de validación y pago utilizan transacciones y bloqueos para proteger cambios concurrentes de estado y stock.

## 6. Arquitectura de compras y Kafka

La API registra la compra y su evento inicial mediante el patrón Transactional Outbox. Un proceso independiente consulta los eventos pendientes en PostgreSQL, publica en Kafka y registra la publicación. Así se evita depender de una escritura simultánea no transaccional en PostgreSQL y Kafka.

El tópico `compras` utiliza tres particiones y un broker Kafka en modo KRaft. La clave de publicación es el identificador de compra. Los consumidores utilizan grupos independientes para que cada responsabilidad reciba los eventos del tópico.

| Grupo | Responsabilidad | Destino |
|---|---|---|
| `vetcare360-validacion-group` | Procesar `compra.creada` | Lambda inventario |
| `vetcare360-pagos-group` | Procesar `compra.validada` | Lambda procesar pago |
| `vetcare360-logs-group` | Registrar eventos de compra | Lambda logs → DynamoDB |

Los tres grupos de consumidores fueron verificados mediante Kafka UI y la CLI de Kafka.

La Lambda de inventario invoca la función SQL `validar_compra`, que comprueba consistencia del total, precios y disponibilidad. La Lambda de pago invoca `procesar_pago`, que vuelve a comprobar stock y, si procede, registra el pago simulado, descuenta existencias, genera la boleta y crea el evento final. Los eventos derivados vuelven a pasar por Outbox. Los estados principales son PENDIENTE, VALIDADA, PAGADA y RECHAZADA.

Kafka UI permite observar tópicos, particiones, mensajes y grupos. No participa en el procesamiento de compras.

## 7. Informes y notificaciones

Los cambios de inventario confirmados en la base de datos generan una notificación hacia SNS. Dos colas SQS reciben los eventos de informes: una activa la Lambda de registro en Supabase y otra la Lambda de notificación, que consulta productos, registra el estado de entrega y utiliza Resend y una API externa de avisos.

Cada cola dispone de una DLQ para aislar mensajes que agotan los reintentos configurados. Las dos ramas son independientes: no se presupone un orden de ejecución entre ellas. La publicación SNS posterior al commit no cuenta con un Outbox persistente equivalente al de compras; una falla de publicación puede requerir recuperación manual.

## 8. Persistencia NoSQL e idempotencia

DynamoDB almacena eventos de compra en `vetcare360-logs`, con `event_id` como clave de partición. La Lambda de logs utiliza escritura condicional para evitar duplicar un evento con el mismo identificador. PostgreSQL conserva el estado transaccional de la compra; DynamoDB conserva su trazabilidad de eventos.

Los procedimientos SQL comprueban el estado de la compra antes de aplicar nuevamente una transición. Estas medidas reducen efectos duplicados ante reintentos. No constituyen una garantía de entrega exactamente una vez de extremo a extremo. Si el publicador falla después de enviar a Kafka y antes de marcar el Outbox, puede volver a publicar.

## 9. CI/CD y despliegue

| Proyecto | Integración continua | Despliegue |
|---|---|---|
| Frontend | Pruebas y compilación Vite verificadas localmente | Integración Git de Vercel |
| Backend | GitHub Actions: pruebas Gradle con PostgreSQL, empaquetado e imagen Docker | GHCR y AWS Systems Manager hacia EC2; comprobación de salud y mecanismo de rollback |
| Lambdas | GitHub Actions: preparación y validación de paquetes | Actualización de las cinco funciones AWS Lambda |
| Consumers | GitHub Actions: sintaxis, pruebas Node.js y validación de Docker Compose | AWS Systems Manager, actualización del repositorio y recreación de servicios en EC2 |

Las ejecuciones verificadas de referencia son backend #41, Lambdas #3 y consumers #5. El frontend registró 14 pruebas locales aprobadas y un despliegue de producción asociado al commit indicado. Los consumers registraron 10 pruebas aprobadas. No se atribuye al frontend un pipeline de pruebas remoto no acreditado.

## 10. Justificación de decisiones

| Decisión | Beneficio | Compromiso |
|---|---|---|
| API Gateway + Cognito | Punto de acceso central y gestión de identidad | Dependencia de configuración cloud y tokens |
| Spring Boot | Organización modular y ecosistema de seguridad y persistencia | Consumo de memoria y mantenimiento del servidor |
| PostgreSQL | Integridad y transacciones de compras | Dependencia de conexión a la base de datos |
| Kafka y grupos independientes | Desacoplamiento y procesamiento por responsabilidades | Operación del broker y consistencia eventual |
| Transactional Outbox | Persistencia de eventos junto con cambios de negocio | Sondeo, latencia y posibilidad de republicación |
| SNS y SQS | Distribución de informes y aislamiento de consumidores | Reintentos, duplicados y supervisión de DLQ |
| Lambda | Ejecución bajo demanda de tareas específicas | Límites de ejecución y dependencias externas |
| DynamoDB | Registro por identificador sin esquema relacional rígido | Consultas condicionadas al diseño de claves |
| Docker y CI/CD | Despliegues reproducibles y automatizados | Gestión de imágenes, permisos y credenciales |

## 11. Seguridad, observabilidad y limitaciones

- HTTPS protege la comunicación del navegador con API Gateway y Cognito. La integración actual Gateway–EC2 utiliza HTTP; no se afirma cifrado integral de extremo a extremo.
- Los secretos deben permanecer en variables de entorno y mecanismos de secretos de despliegue, nunca en documentación ni repositorios. No se certifica una auditoría completa de exposición histórica de credenciales.
- El broker único con factor de replicación 1 no ofrece tolerancia a la caída del broker. Las instancias EC2 tampoco constituyen una arquitectura de alta disponibilidad.
- CloudWatch, logs de contenedores, Kafka UI, estados de Outbox y registros de notificación permiten diagnosticar operaciones. No se ha acreditado una plataforma integral de alertas ni pruebas de carga.
- Los pagos son simulados, sin cobro real. El envío de correo está limitado por la configuración de Resend y el entorno académico.
- El entorno AWS Academy utiliza credenciales temporales y puede detener recursos; los cambios de IP pública de EC2 pueden exigir actualizar las integraciones actuales.
- La protección de las tablas heredadas y la revisión completa de políticas RLS y exposición directa de servicios quedan como mejoras de seguridad; no se afirma aislamiento total de infraestructura.
- No se han acreditado pruebas exhaustivas de recuperación ante desastres, concurrencia masiva o disponibilidad contractual.

## 12. Relación con los diagramas C4

El C2 se encuentra en el repositorio backend, mostrando los servicios y proveedores conectados. Cada uno de los cuatro repositorios contiene un C3 propio, basado en sus componentes reales. Los nombres concretos de clases, módulos y relaciones se comprobarán con los árboles de archivos antes de cerrar los diagramas. Los flujos funcionales se describen en `05-flujos-de-aplicacion.md` y las evidencias de ejecución se consolidarán en `07-evidencias-y-pruebas.md`.

## 13. Patrón Backend for Frontend (BFF)

VetCare360 incorpora un BFF como módulo interno de Spring Boot, sin infraestructura adicional.

### Endpoint

GET /api/bff/cliente/dashboard

Permite obtener mascotas, citas médicas y compras del cliente autenticado mediante una respuesta agrupada.

### Componentes

| Componente | Responsabilidad |
|---|---|
| BffController | Recibe la solicitud y obtiene la identidad del JWT |
| BffService | Coordina las consultas de mascotas, citas y compras |
| ClienteDashboardResponseDto | Agrupa los resultados |
| SecurityConfig | Restringe el acceso al rol Cliente |
| DashboardCliente.tsx | Presenta el resumen personalizado |
| services/api.ts | Consume el BFF mediante API Gateway |

### Flujo de comunicación

React -> API Gateway -> BffController -> BffService -> Servicios de negocio -> Supabase.

### Beneficios

- Centraliza la composición de información.
- Simplifica el consumo de datos desde React.
- Reutiliza los servicios existentes.
- Mantiene las restricciones por rol y propietario.
- No requiere recursos adicionales en AWS.

El BFF centraliza las consultas del resumen. Las demás funcionalidades conservan sus endpoints independientes.
