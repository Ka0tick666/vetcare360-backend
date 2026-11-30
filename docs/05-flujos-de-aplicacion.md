# 05. Flujos de aplicación — VetCare360

**Asignatura:** Desarrollo Cloud Native I — Duoc UC  
**Evaluación:** Entrega final  
**Proyecto:** VetCare360

## 1. Propósito

Describir la interacción entre usuarios, componentes y servicios de la solución implementada. Los diagramas representan flujos funcionales y técnicos; no sustituyen los diagramas C4 de arquitectura.

## 2. Autenticación y autorización

1. El usuario inicia sesión mediante Amazon Cognito desde React, desplegado en Vercel.
2. Cognito autentica al usuario y entrega tokens. Los grupos Admin, Veterinario y Cliente determinan los perfiles.
3. React envía el access token mediante Authorization Bearer a API Gateway para las operaciones de negocio.
4. El autorizador JWT de Gateway valida el token y reenvía la solicitud al backend Spring Boot en EC2.
5. Spring Security valida el token y aplica las reglas de acceso. Los servicios verifican además la propiedad de los datos cuando corresponde.
6. El backend devuelve la respuesta a través de Gateway. Una solicitud sin autenticación o sin permiso puede recibir 401 o 403, respectivamente.

```mermaid
sequenceDiagram
 actor U as Usuario
 participant R as React
 participant C as Cognito
 participant G as API Gateway
 participant B as Spring Boot
 U->>R: Iniciar sesión
 R->>C: Autenticación OIDC
 C-->>R: Tokens
 R->>G: Solicitud con access token
 G->>G: Validar JWT
 G->>B: Reenviar solicitud y token
 B->>B: Validar rol y propiedad
 B-->>G: Respuesta
 G-->>R: Resultado
```

## 3. Gestión clínica

El administrador y el veterinario pueden consultar mascotas y citas de los clientes. El cliente solo accede a sus propios registros. El backend identifica al cliente mediante el identificador sub del JWT, sin confiar exclusivamente en los controles de la interfaz.

### Mascotas

- Registrar o editar una mascota mediante el formulario de React.
- Enviar la solicitud a Gateway y al servicio de mascotas del backend.
- Validar datos y propietario; persistir en PostgreSQL de Supabase.
- Actualizar la interfaz con la respuesta.
- La eliminación corresponde al administrador y puede ser rechazada con 409 si existen citas vinculadas.

### Citas

Se comprueba la relación entre mascota y propietario y se valida la fecha y hora al crear o editar. El personal autorizado confirma o finaliza citas; el cliente puede cancelar las propias según el estado permitido.

```mermaid
stateDiagram-v2
 [*] --> Pendiente
 Pendiente --> Confirmada: Personal autorizado
 Pendiente --> Cancelada: Usuario autorizado
 Confirmada --> Finalizada: Personal autorizado
 Confirmada --> Cancelada: Usuario autorizado
```

No se acredita un mecanismo de prevención de reservas simultáneas para el mismo horario.

## 4. Productos e inventario

Administrador y veterinario pueden crear y editar productos; solo el administrador puede eliminarlos. El cliente consulta el catálogo. Las solicitudes pasan por Gateway y Spring Boot, que valida permisos y persiste los cambios en Supabase. Después de confirmar la transacción de inventario, el backend intenta publicar un evento de informe en SNS. Si la operación de base de datos falla, no se ejecuta el listener posterior al commit. No se ha acreditado una prueba exhaustiva de ese escenario ni existe un Outbox persistente para estos informes.

## 5. Compra y pago simulado

**Actor:** Cliente autenticado. **Precondiciones:** productos disponibles y cantidades válidas.

1. El cliente selecciona productos y solicita la compra desde React.
2. Gateway valida el JWT y reenvía la solicitud a Spring Boot.
3. El backend registra la compra PENDIENTE, sus detalles y el evento compra.creada en el Outbox de Supabase. La solicitud utiliza una clave de idempotencia; se comprobó la repetición de una solicitud y el rechazo de un contenido distinto con la misma clave.
4. El publicador Outbox consulta eventos pendientes y los envía al tópico compras de Kafka, usando compra_id como clave. Marca los eventos publicados después del envío satisfactorio.
5. El consumer de validación recibe compra.creada e invoca la Lambda de inventario. Esta ejecuta validar_compra en Supabase, comprueba importes, precios y stock, y registra VALIDADA o RECHAZADA junto con el evento correspondiente.
6. El Outbox publica compra.validada. El consumer de pagos invoca la Lambda procesar-pago, que ejecuta procesar_pago en Supabase.
7. La operación vuelve a comprobar stock y bloquea los registros necesarios. Si procede, registra el pago SIMULADO aprobado, descuenta existencias, genera la boleta, cambia el estado a PAGADA y registra compra.pagada en el Outbox. Si no procede, registra el rechazo correspondiente.
8. El cliente consulta el estado y su historial a través de la API. No se realiza ningún cargo bancario real.

```mermaid
sequenceDiagram
 actor C as Cliente
 participant R as React
 participant G as Gateway
 participant B as Backend
 participant S as Supabase
 participant O as Outbox
 participant K as Kafka
 participant V as Consumer validación
 participant L as Lambda inventario
 participant P as Consumer pagos
 participant F as Lambda pago
 C->>R: Confirmar compra
 R->>G: POST compra + JWT
 G->>B: Solicitud autorizada
 B->>S: Compra, detalles y evento
 B-->>G: 202 Accepted
 G-->>R: Compra pendiente
 O->>S: Leer Outbox
 O->>K: compra.creada
 K->>V: Evento
 V->>L: Invocar
 L->>S: validar_compra
 alt Validación correcta
 O->>S: Leer nuevo evento
 O->>K: compra.validada
 K->>P: Evento
 P->>F: Invocar
 F->>S: procesar_pago
 O->>S: Leer resultado
 O->>K: compra.pagada o compra.rechazada
 else Validación rechazada
 O->>S: Leer nuevo evento
 O->>K: compra.rechazada
 end
 R->>G: Consultar estado e historial
 G->>B: Consulta autorizada
 B->>S: Leer compras propias
 S-->>B: Resultado
 B-->>G: Estado
 G-->>R: Estado actualizado
```

```mermaid
stateDiagram-v2
 [*] --> PENDIENTE
 PENDIENTE --> VALIDADA
 PENDIENTE --> RECHAZADA
 VALIDADA --> PAGADA
 VALIDADA --> RECHAZADA
```

## 6. Kafka y registro de eventos

El tópico compras tiene tres particiones y un broker. Los grupos independientes son vetcare360-validacion-group, vetcare360-pagos-group y el grupo del consumer de logs. Cada grupo recibe los eventos independientemente; validación y pagos filtran los tipos que les corresponden. El publicador Outbox no es un cuarto grupo consumidor.

El consumer de logs invoca la Lambda vetcare360-logs-dynamodb, que registra el evento en la tabla vetcare360-logs de DynamoDB. La clave event_id y la escritura condicional permiten reconocer duplicados. Las operaciones SQL de compra también controlan estados y repeticiones. Esto no implica una garantía global de entrega exactamente una vez.

```mermaid
flowchart LR
 S[(Supabase Outbox)] --> O[Publicador Outbox]
 O --> K[Kafka compras]
 K --> V[Consumer validación]
 K --> P[Consumer pagos]
 K --> L[Consumer logs]
 V --> I[Lambda inventario]
 P --> F[Lambda procesar pago]
 L --> D[Lambda logs]
 I --> S
 F --> S
 D --> N[(DynamoDB)]
```

## 7. Informes y correo electrónico

El registro, edición o eliminación de productos genera un evento de informe después del commit. SNS distribuye el evento a dos colas SQS independientes, cada una con su Lambda y una cola de mensajes fallidos (DLQ).

- Rama de registro: persiste el informe en Supabase con control de duplicados por event_id.
- Rama de notificación: consulta productos, registra y controla el estado de la notificación en Supabase, genera el resumen y llama al servicio externo de avisos y a Resend para el envío de correo. Los mecanismos de reserva e idempotencia reducen duplicados.
- Si una ejecución falla, SQS permite reintentos y eventual traslado a DLQ según la configuración. No se garantiza el orden entre las dos ramas.

```mermaid
flowchart TD
 A[React: cambio de producto] --> G[API Gateway]
 G --> B[Spring Boot]
 B --> S[(Supabase)]
 B -->|Después del commit| N[SNS informes]
 N --> Q1[SQS registro]
 N --> Q2[SQS notificación]
 Q1 --> L1[Lambda registro]
 Q2 --> L2[Lambda notificación]
 Q1 -. Fallos reiterados .-> D1[DLQ registro]
 Q2 -. Fallos reiterados .-> D2[DLQ notificación]
 L1 --> S
 L2 --> S
 L2 --> E[Resend]
 L2 --> X[API externa de avisos]
 E --> C[Correo de prueba]
```

El envío utiliza Resend en el entorno de prueba; no se afirma que se envíen correos a todos los clientes ni que exista una garantía de entrega universal.

## 8. Historial de compras

El cliente autenticado consulta sus compras desde React. Gateway reenvía el token y el backend filtra por la identidad del cliente antes de consultar Supabase. Se presentan los estados y datos disponibles de las compras. Se verificó que un cliente no pudiera consultar una compra ajena en una dirección de la prueba de aislamiento; no se afirma cobertura exhaustiva de todas las combinaciones.

## 9. Perfil de usuario

Los tres perfiles pueden consultar y actualizar su perfil mediante GET y PUT /api/perfil. El nombre y teléfono son editables; correo y rol se muestran como datos no editables. Las operaciones de cambio de contraseña y verificación del teléfono se realizan directamente contra Cognito por HTTPS, por tratarse de operaciones de identidad y no de acceso directo a la API de negocio. No se acredita una prueba completa de verificación por SMS.

## 10. Evidencia funcional y límites

- Compra de prueba por $7.500 CLP: estado PAGADA, pago simulado, boleta y tres eventos de compra publicados y registrados en DynamoDB.
- Compra de prueba por $55.000 CLP: pago simulado aprobado, tres detalles, boleta y eventos registrados; se comprobó la disminución de stock.
- Kafka: 37 mensajes en compras y lag cero en las tres particiones para cada uno de los tres grupos en la revisión realizada. El número incluye mensajes de prueba y no equivale a compras únicas.
- Informes: se comprobaron correos y registros de notificación para creación, edición y eliminación de un producto.
- El broker único no ofrece alta disponibilidad; Gateway se comunica con EC2 mediante HTTP en la configuración actual. No se realizaron pruebas exhaustivas de carga, recuperación ante desastres ni entrega exactamente una vez.

Estos resultados corresponden a las pruebas realizadas durante el desarrollo; no constituyen una nueva ejecución de pruebas al redactar este documento.
