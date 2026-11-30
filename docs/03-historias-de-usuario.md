# VetCare360 — Historias de usuario y casos de uso

**Asignatura:** Desarrollo Cloud Native I — Evaluación final

## 1. Propósito

Este documento describe las necesidades de los actores y su relación con los requerimientos definidos en [02-requerimientos.md](02-requerimientos.md). Los criterios de aceptación describen el comportamiento esperado; no sustituyen las evidencias de ejecución ni implican que todos los escenarios hayan sido probados.

## 2. Actores

| Actor | Responsabilidad |
|---|---|
| Administrador (Admin) | Supervisar usuarios, gestionar información clínica e inventario. |
| Veterinario | Gestionar mascotas, citas y productos dentro de sus permisos. |
| Cliente | Administrar sus mascotas y citas, comprar productos y consultar su historial. |
| Servicios automáticos | Procesar eventos, validar compras, simular pagos, generar informes y registrar trazabilidad. |

## 3. Historias de usuario y criterios de aceptación

| ID | Historia de usuario | RF | Criterios de aceptación |
|---|---|---|---|
| HU-01 | Como usuario, quiero iniciar sesión para acceder a las funciones de mi perfil. | RF-01, RF-02 | Cognito autentica al usuario; la API valida el JWT; las operaciones no autorizadas se rechazan. |
| HU-02 | Como usuario, quiero consultar y actualizar mi perfil para mantener mis datos vigentes. | RF-03 | Se muestran los datos propios; nombre y teléfono son editables; correo y rol no se modifican desde el perfil. |
| HU-03 | Como usuario, quiero cambiar mi contraseña para proteger mi cuenta. | RF-04 | Se requiere sesión válida y contraseña actual; Cognito acepta o rechaza la solicitud. |
| HU-04 | Como administrador, quiero consultar usuarios para conocer las cuentas y perfiles registrados. | RF-05 | Se permite consultar usuarios; el cliente no accede al listado administrativo. |
| HU-05 | Como veterinario, quiero consultar clientes para asociar mascotas y citas a sus propietarios. | RF-05, RF-06, RF-08 | Se muestran clientes habilitados para la gestión clínica; no se otorgan permisos administrativos de cuentas. |
| HU-06 | Como administrador o veterinario, quiero registrar y editar mascotas para mantener su información actualizada. | RF-06 | Se validan los datos y el propietario; la edición conserva la asociación de propiedad. |
| HU-07 | Como administrador, quiero eliminar mascotas cuando corresponda para mantener los registros. | RF-07 | Solo Admin puede solicitar la eliminación; una mascota vinculada a citas no puede eliminarse. |
| HU-08 | Como cliente, quiero consultar, registrar y editar mis mascotas para gestionar sus datos. | RF-02, RF-06 | Solo se permite acceder a mascotas propias; no se permite eliminar mascotas. |
| HU-09 | Como cliente, quiero solicitar y consultar citas para mis mascotas. | RF-08 | La mascota pertenece al cliente; la fecha y hora de una nueva cita son futuras; la cita comienza Pendiente. |
| HU-10 | Como cliente, quiero cancelar una cita propia cuando ya no pueda asistir. | RF-09 | Solo se permite cancelar citas propias en estados admitidos; no se permite confirmar ni finalizar. |
| HU-11 | Como administrador o veterinario, quiero gestionar citas para organizar la atención. | RF-08, RF-09 | Se pueden consultar y registrar citas; editar citas pendientes o confirmadas; confirmar, cancelar o finalizar según las transiciones admitidas. |
| HU-12 | Como usuario autorizado, quiero consultar el catálogo para conocer productos y existencias. | RF-10 | Se muestran los productos disponibles para consulta y sus datos de inventario. |
| HU-13 | Como administrador o veterinario, quiero registrar y actualizar productos para mantener el inventario. | RF-11, RF-18 | Los cambios válidos se guardan; se genera una notificación posterior al commit. |
| HU-14 | Como administrador, quiero eliminar productos cuando corresponda para mantener el catálogo. | RF-11, RF-18 | La eliminación se restringe a Admin; si se confirma, genera una notificación de inventario. |
| HU-15 | Como cliente, quiero preparar un carrito y solicitar una compra para adquirir productos. | RF-12, RF-13 | Se seleccionan productos y cantidades; la API registra compra, detalles y evento inicial; el estado inicial es PENDIENTE. |
| HU-16 | Como cliente, quiero que mi compra sea validada y procesada para conocer su resultado. | RF-14, RF-15, RF-16 | Se comprueban importes y stock; el pago es simulado; una compra aprobada descuenta stock y genera comprobante interno; una repetición no duplica los efectos. |
| HU-17 | Como cliente, quiero consultar mi historial para revisar estados y compras anteriores. | RF-17 | Solo aparecen compras propias; el acceso a compras ajenas se rechaza. |
| HU-18 | Como responsable del inventario, quiero recibir informes de cambios para conocer las modificaciones realizadas. | RF-18, RF-19 | El evento se distribuye a dos colas; se registra el informe y se gestiona el correo al destinatario configurado. |
| HU-19 | Como responsable técnico, quiero consultar eventos de compra para seguir su procesamiento. | RF-20, RF-21 | Los eventos se registran en DynamoDB por event_id; Kafka UI permite inspeccionar mensajes, particiones y grupos. |

## 4. Casos de uso funcionales

### CU-01 — Autenticación y autorización
- **Actores:** Admin, Veterinario, Cliente. **RF:** 01, 02. **HU:** 01.
- **Precondición:** cuenta habilitada en Cognito con un rol autorizado.
- **Flujo principal:** el usuario inicia sesión mediante Cognito; el frontend obtiene el token; las solicitudes de negocio pasan por API Gateway; el backend valida el token y los permisos; se presenta la funcionalidad correspondiente.
- **Alternativas:** credenciales inválidas, token vencido o permiso insuficiente impiden el acceso correspondiente.
- **Postcondición:** sesión autenticada con acceso limitado por rol.

### CU-02 — Gestionar perfil
- **Actores:** los tres roles. **RF:** 03, 04. **HU:** 02, 03.
- **Precondición:** sesión válida.
- **Flujo:** consultar perfil propio, editar nombre o teléfono y guardar mediante la API; para cambiar contraseña, enviar la contraseña actual y la nueva a Cognito mediante HTTPS.
- **Alternativas:** datos inválidos o rechazo de Cognito; la verificación del teléfono puede requerir un código.
- **Postcondición:** datos autorizados actualizados si la operación es exitosa; rol y correo no editables desde el perfil.

### CU-03 — Consultar usuarios y clientes
- **Actores:** Admin, Veterinario. **RF:** 05. **HU:** 04, 05.
- **Precondición:** sesión con rol correspondiente.
- **Flujo:** solicitar listado mediante API Gateway; el backend consulta Cognito; Admin obtiene el listado de usuarios y Veterinario el listado de clientes para gestión clínica.
- **Alternativa:** acceso no autorizado rechazado.
- **Postcondición:** listado disponible sin modificar cuentas.

### CU-04 — Gestionar mascotas
- **Actores:** los tres roles. **RF:** 06, 07. **HU:** 06, 07, 08.
- **Precondición:** sesión válida; propietario habilitado para el registro.
- **Flujo:** consultar mascotas según rol; registrar o editar datos; validar nombre, especie, edad y propiedad; persistir en Supabase. Admin puede solicitar eliminación.
- **Alternativas:** datos inválidos, acceso a mascota ajena por Cliente, eliminación sin permiso o mascota vinculada a citas; se rechaza la operación.
- **Postcondición:** registro actualizado o eliminado únicamente cuando corresponde.

### CU-05 — Gestionar citas
- **Actores:** los tres roles. **RF:** 08, 09. **HU:** 09, 10, 11.
- **Precondición:** sesión válida y mascota asociada a su propietario.
- **Flujo:** seleccionar mascota y fecha futura; registrar cita Pendiente; consultar citas según rol; el personal puede editar citas pendientes o confirmadas y realizar transiciones autorizadas.
- **Alternativas:** fecha inválida, acceso ajeno o transición no permitida; Cliente solo puede cancelar citas propias cuando corresponde.
- **Postcondición:** cita persistida con estado válido.
- **Transiciones:** Pendiente → Confirmada o Cancelada; Confirmada → Finalizada o Cancelada. Finalizada y Cancelada son estados terminales.

### CU-06 — Gestionar catálogo e inventario
- **Actores:** los tres roles para consulta; Admin y Veterinario para escritura. **RF:** 10, 11, 18. **HU:** 12, 13, 14.
- **Precondición:** sesión y permiso correspondiente.
- **Flujo:** consultar productos; personal autorizado registra o edita; Admin puede eliminar; el backend confirma la operación en PostgreSQL y publica el evento de inventario después del commit.
- **Alternativas:** datos inválidos, restricciones de integridad o permisos insuficientes. Si falla la publicación posterior al commit, se registra el error; no se garantiza reintento persistente de esta notificación.
- **Postcondición:** inventario actualizado si la operación fue exitosa.

### CU-07 — Solicitar compra
- **Actor:** Cliente. **RF:** 12, 13. **HU:** 15.
- **Precondición:** sesión válida y carrito con productos y cantidades válidos.
- **Flujo:** preparar carrito; enviar solicitud con identificador de idempotencia; la API valida la solicitud y registra compra, detalles y evento Outbox en PostgreSQL; devuelve la compra para seguimiento asíncrono.
- **Alternativas:** solicitud inválida o rol no autorizado; repetir la misma solicitud con la misma clave recupera la compra existente; reutilizar la clave con contenido distinto genera conflicto.
- **Postcondición:** compra PENDIENTE y evento inicial persistido para publicación.

### CU-08 — Consultar historial
- **Actor:** Cliente. **RF:** 17. **HU:** 17.
- **Precondición:** sesión válida.
- **Flujo:** acceder al historial; solicitar compras por API Gateway; el backend filtra por identidad del cliente; mostrar estados y detalles disponibles.
- **Alternativas:** historial vacío o intento de consultar una compra ajena; no se exponen registros de terceros.
- **Postcondición:** información propia consultada sin modificar compras.

## 5. Casos de uso técnicos y automáticos

### CU-09 — Validar y procesar compra
- **Actores técnicos:** Outbox, Kafka, consumers de validación y pagos, Lambdas de inventario y pago, Supabase. **RF:** 14, 15, 16. **HU:** 16.
- **Precondición:** compra registrada con evento compra.creada persistido.
- **Flujo principal:** Outbox publica en el tópico compras usando compra_id como clave; el consumer de validación recibe el evento e invoca la Lambda de inventario; la función SQL comprueba importes, precios y stock; se registra VALIDADA y un nuevo evento Outbox; el consumer de pagos recibe compra.validada e invoca la Lambda de pago; la función SQL comprueba nuevamente stock, registra pago simulado aprobado, descuenta existencias y genera boleta interna; la compra queda PAGADA y se publica compra.pagada.
- **Alternativas:** validación fallida o stock insuficiente durante el pago conduce a RECHAZADA y su evento; los reintentos de operaciones ya procesadas no deben duplicar sus efectos; errores de infraestructura pueden retrasar el procesamiento.
- **Postcondición:** compra en estado final si el flujo concluye; efectos de pago aprobado persistidos en una transacción. No existe cobro real.

### CU-10 — Registrar eventos de compra
- **Actores técnicos:** Kafka, consumer de logs, Lambda de logs y DynamoDB. **RF:** 20. **HU:** 19.
- **Precondición:** evento válido publicado en compras.
- **Flujo:** el consumer de logs recibe el evento mediante su grupo independiente; invoca la Lambda; esta almacena el evento usando event_id como clave primaria.
- **Alternativa:** un event_id existente no genera un segundo registro; errores de invocación se tratan como fallos de procesamiento.
- **Postcondición:** evento disponible para trazabilidad. Esto no implica entrega exactly-once de extremo a extremo.

### CU-11 — Distribuir informes y notificaciones
- **Actores técnicos:** backend, SNS, dos SQS, Lambdas de informes, Supabase, servicio externo de avisos y Resend. **RF:** 18, 19. **HU:** 18.
- **Precondición:** evento de informe publicado en SNS, por ejemplo tras un cambio confirmado de inventario.
- **Flujo:** SNS distribuye el evento a ambas colas; una Lambda registra el informe en Supabase; la otra consulta inventario, gestiona el estado de notificación, envía el aviso externo y solicita el correo a Resend para el destinatario configurado.
- **Alternativas:** errores de procesamiento permiten reintentos en SQS y eventual envío a DLQ; los identificadores de evento permiten controlar duplicados. Las dos ramas son independientes y no se garantiza su orden relativo.
- **Postcondición:** informe registrado y notificación gestionada; la recepción de correo depende del proveedor y de la configuración de pruebas.

### CU-12 — Supervisar Kafka
- **Actor:** responsable técnico. **RF:** 21. **HU:** 19.
- **Precondición:** acceso autorizado al entorno y Kafka UI operativo.
- **Flujo:** abrir Kafka UI mediante el túnel SSM configurado; consultar broker, tópico compras, particiones, mensajes y grupos; complementar con métricas de lag mediante CLI cuando la interfaz no las muestra.
- **Alternativa:** entorno académico detenido o túnel desconectado impide la consulta.
- **Postcondición:** información de supervisión disponible; no se modifican eventos ni offsets.

## 6. Trazabilidad y alcance de validación

Las 19 historias cubren los 21 requerimientos funcionales. Los casos de uso técnicos complementan las historias orientadas a usuarios y no representan pantallas adicionales. Los RNF-01 a RNF-14 se aplican transversalmente según el documento de requerimientos: seguridad e integración (CU-01 a CU-08), integridad e idempotencia (CU-06 a CU-11), desacoplamiento, recuperación y observabilidad (CU-09 a CU-12), y mantenibilidad, despliegue, disponibilidad, usabilidad y escalabilidad a nivel de sistema.

Los escenarios principales de compra, registro de eventos, informes y gestión por roles cuentan con pruebas previas. Los criterios alternativos se documentan como comportamiento esperado o implementado, no como certificación exhaustiva. La eliminación exitosa de una mascota sin citas, las pruebas de carga y la recuperación integral ante fallos prolongados no se dan por comprobadas. El pago y la boleta son simulados; no se incluyen cobros reales, emisión tributaria ni prevención de citas simultáneas como funcionalidades certificadas.
