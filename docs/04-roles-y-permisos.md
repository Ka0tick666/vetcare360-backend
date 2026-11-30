# VetCare360 — Roles y permisos

**Documento 04 | Desarrollo Cloud Native I | Evaluación final**

## 1. Propósito

Definir los perfiles de acceso, las restricciones sobre los recursos y los mecanismos de autenticación y autorización de VetCare360. El sistema aplica control de acceso basado en roles y propiedad de los datos.

## 2. Perfiles

- **Admin:** supervisa usuarios, mascotas, citas e inventario. Puede eliminar productos y mascotas, sujeto a las restricciones de integridad de la base de datos.
- **Veterinario:** administra la atención clínica, consulta clientes y registra o actualiza productos. No administra cuentas ni elimina mascotas o productos.
- **Cliente:** consulta el catálogo, realiza compras simuladas y consulta su historial. Gestiona sus propias mascotas y citas dentro de las restricciones de estado.

## 3. Matriz de permisos

| Operación | Admin | Veterinario | Cliente |
|---|---|---|---|
| Consultar y editar perfil propio | Sí | Sí | Sí |
| Cambiar contraseña propia | Sí | Sí | Sí |
| Consultar usuarios | Sí | Solo clientes | No |
| Consultar mascotas | Todas | Todas | Propias |
| Registrar y editar mascotas | Sí | Sí | Propias |
| Eliminar mascotas | Sí, sujeto a integridad | No | No |
| Consultar citas | Todas | Todas | Propias |
| Crear citas | Sí | Sí | Propias |
| Editar datos de citas | Según estado | Según estado | No se acredita edición general |
| Confirmar o finalizar citas | Sí | Sí | No |
| Cancelar citas | Según estado | Según estado | Propias, según estado |
| Consultar productos | Sí | Sí | Sí |
| Crear y editar productos | Sí | Sí | No |
| Eliminar productos | Sí | No | No |
| Realizar compras simuladas | No | No | Sí |
| Consultar compras e historial propio | No | No | Sí |

La consulta de usuarios no implica permiso para crear, eliminar o cambiar roles de cuentas. Estas operaciones no se acreditan como funcionalidades implementadas en este documento.

## 4. Autenticación con Amazon Cognito

Cognito administra la identidad mediante un User Pool, un App Client y tres grupos: `Admin`, `Veterinario` y `Cliente`. El frontend React utiliza el flujo de autenticación OIDC. Los tokens de acceso permiten identificar al usuario mediante `sub` y conocer sus grupos mediante `cognito:groups`.

El correo y el rol se presentan como datos de solo lectura en el perfil. El cambio de contraseña y la verificación del atributo telefónico se realizan directamente contra Cognito mediante HTTPS; no son llamadas directas a la API de negocio.

## 5. Autorización por capas

1. React presenta las pantallas y acciones correspondientes al perfil autenticado. Esta medida mejora la experiencia, pero no constituye una barrera de seguridad suficiente.
2. Las solicitudes de negocio se envían a API Gateway con `Authorization: Bearer <access_token>`.
3. El autorizador JWT de API Gateway verifica los parámetros de confianza configurados y reenvía la solicitud al backend. La ruta de salud y las solicitudes preflight tienen tratamiento diferenciado.
4. Spring Security valida el token, su emisor, cliente y tipo de uso; transforma los grupos en autoridades con prefijo `ROLE_` y aplica las reglas de acceso. Las rutas no autorizadas explícitamente se deniegan.
5. La capa de servicio comprueba la propiedad de los recursos y las reglas de negocio antes de acceder a PostgreSQL en Supabase.

```mermaid
flowchart TD
 A[Usuario] --> B[React en Vercel]
 B <-->|Autenticación e identidad HTTPS| C[Amazon Cognito]
 B -->|HTTPS y JWT| D[API Gateway]
 D -->|HTTP y token| E[Spring Security en EC2]
 E --> F[Servicios: rol y propiedad]
 F --> G[(Supabase PostgreSQL)]
```

## 6. Propiedad e integridad

El identificador `sub` del token permite asociar al cliente con sus mascotas, citas y compras. El backend no debe confiar únicamente en identificadores proporcionados por la interfaz. Un cliente no puede consultar compras ajenas; una prueba de acceso cruzado devolvió HTTP 404. La relación entre mascota y propietario también se protege mediante una clave foránea compuesta en las citas. La eliminación de mascotas con citas asociadas está restringida.

Las citas utilizan los estados Pendiente, Confirmada, Cancelada y Finalizada. La confirmación y finalización corresponden al personal autorizado; el cliente puede cancelar sus citas cuando el estado lo permite. Las transiciones no son equivalentes a una edición libre de estado.

## 7. Endpoints representativos

| Ruta | Control principal |
|---|---|
| `/api/health` | Comprobación pública de disponibilidad |
| `/api/perfil` | Identidad autenticada; perfil propio |
| `/api/mascotas` | Rol y propiedad |
| `/api/citas` | Rol, propiedad y estado |
| `/api/admin/usuarios` | Admin |
| `/api/veterinario/clientes` | Consulta clínica autorizada |

Las rutas de productos y compras siguen la matriz de permisos anterior. La tabla es representativa, no un inventario exhaustivo de métodos HTTP.

## 8. Procesos internos

Los consumidores Kafka y las funciones Lambda actúan como componentes técnicos, no como perfiles humanos. Utilizan permisos IAM y credenciales de servicio para invocar funciones, registrar eventos en DynamoDB y operar sobre Supabase. Las credenciales no deben almacenarse en el código ni exponerse en el frontend o en la documentación. Las funciones de validación y procesamiento de compras se ejecutan con permisos de servicio y aplican controles de estado e idempotencia en la base de datos.

## 9. Evidencias de autorización

| Prueba realizada | Resultado observado |
|---|---|
| Solicitud protegida sin token | HTTP 401 |
| Cliente intentando modificar inventario | HTTP 403 |
| Personal intentando realizar compras | HTTP 403 |
| Veterinario intentando eliminar productos | HTTP 403 |
| Cliente consultando compra ajena | HTTP 404 |
| Cliente consultando compra propia | HTTP 200 |
| Eliminar mascota con citas vinculadas | HTTP 409 |

Se realizaron además comprobaciones funcionales de interfaz para los tres perfiles. Estas evidencias no equivalen a una auditoría exhaustiva de todos los endpoints ni de todas las combinaciones de permisos.

## 10. Limitaciones y mejoras

- La integración actual de API Gateway hacia EC2 utiliza HTTP; no existe cifrado de extremo a extremo en ese tramo.
- No se acredita aislamiento de red completo del backend ni una auditoría integral de permisos IAM.
- Algunas tablas heredadas no tienen RLS habilitado; debe revisarse la exposición mediante la API de datos de Supabase antes de considerar completa la protección de acceso directo.
- No se ha comprobado exhaustivamente la asignación simultánea de varios grupos, la eliminación de mascotas sin citas ni todas las combinaciones de estados y roles.
- Los pagos son simulados y no se procesan datos bancarios reales.

Estas limitaciones se registran como oportunidades de mejora, no como capacidades ya implementadas.

## 11. Conclusión

VetCare360 separa autenticación, autorización por rol y autorización por propiedad. La interfaz facilita el acceso a las funciones permitidas, mientras que el backend aplica las restricciones de negocio y la base de datos protege relaciones críticas. El diseño permite explicar los controles implementados y distinguirlos de las mejoras pendientes.
