# VetCare360 --- Requerimientos del sistema

**Asignatura:** Desarrollo Cloud Native I --- DSY1107, sección 004D\
**Evaluación:** Parcial 5\
**Documento:** 02 --- Requerimientos funcionales y no funcionales

## 1. Propósito y alcance

VetCare360 es una plataforma académica de gestión veterinaria que integra administración de usuarios, mascotas, citas, inventario y compras simuladas. El sistema utiliza servicios cloud y procesamiento asíncrono para separar las responsabilidades de negocio, notificación y auditoría.

El alcance comprende los perfiles Administrador, Veterinario y Cliente. No incluye cobros reales, emisión tributaria certificada, diagnóstico clínico automatizado ni garantías de disponibilidad comercial.

## 2. Requerimientos funcionales (RF)

  ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------
  ID                      Requerimiento                                   Criterio de aceptación
  ----------------------- ----------------------------------------------- ------------------------------------------------------------------------------------------------------------------------------------------------
  RF-01                   Autenticar usuarios mediante Cognito.           Una sesión válida permite ingresar; una sesión expirada o sin rol autorizado se rechaza.

  RF-02                   Autorizar operaciones según el rol.             La API valida el JWT y restringe las operaciones no permitidas.

  RF-03                   Consultar y actualizar el perfil propio.        El usuario puede consultar sus datos y modificar los campos habilitados; el rol no es editable.

  RF-04                   Gestionar la contraseña mediante Cognito.       El cambio requiere una sesión válida y la contraseña actual.

  RF-05                   Consultar usuarios registrados.                 El administrador puede consultar usuarios; el veterinario puede consultar clientes para la gestión clínica.

  RF-06                   Gestionar mascotas.                             El personal autorizado registra y edita mascotas; el cliente solo accede a las propias.

  RF-07                   Eliminar mascotas según permisos.               Solo el administrador puede solicitar eliminación; se impide eliminar registros vinculados a citas.

  RF-08                   Gestionar citas.                                Se pueden registrar y consultar citas según el rol y la propiedad de los datos.

  RF-09                   Controlar estados de citas.                     El personal autorizado confirma, cancela o finaliza según las transiciones permitidas; el cliente puede cancelar sus citas cuando corresponda.

  RF-10                   Consultar catálogo e inventario.                Los usuarios autorizados pueden consultar productos y existencias.

  RF-11                   Administrar productos.                          Administrador y veterinario pueden crear y editar; la eliminación corresponde al administrador.

  RF-12                   Gestionar carrito de compras.                   El cliente puede agregar productos y preparar una solicitud de compra.

  RF-13                   Registrar compras.                              La API registra la compra y sus detalles con estado PENDIENTE y genera un evento de creación.

  RF-14                   Validar compras de forma asíncrona.             El consumer de validación invoca su Lambda; se comprueban importes y existencias y se genera el evento correspondiente.

  RF-15                   Procesar pagos simulados.                       El consumer de pagos invoca su Lambda; una compra válida puede finalizar como PAGADA o RECHAZADA.

  RF-16                   Actualizar existencias y generar comprobante.   Una compra pagada descuenta stock y genera una boleta interna simulada, sin duplicar el efecto ante una repetición de la operación.

  RF-17                   Consultar historial de compras.                 El cliente visualiza sus propias compras y estados; no puede consultar las de otros clientes.

  RF-18                   Generar notificaciones de inventario.           Crear, editar o eliminar productos genera una notificación después de confirmar la operación en la base de datos.

  RF-19                   Registrar informes y enviar correos.            SNS distribuye eventos a dos SQS; sus Lambdas registran información y gestionan la notificación mediante Resend.

  RF-20                   Registrar eventos de compras.                   El consumer de logs invoca una Lambda que almacena eventos en DynamoDB utilizando event_id como identificador.

  RF-21                   Supervisar Kafka.                               Kafka UI permite consultar el tópico compras, sus mensajes, particiones y grupos de consumidores.
  ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------

## 3. Requerimientos no funcionales (RNF)

Los criterios siguientes distinguen las capacidades comprobadas de las metas o limitaciones pendientes. No constituyen acuerdos de nivel de servicio.

  ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------
  ID                Atributo           Requerimiento y criterio verificable                                                                                                               Estado
  ----------------- ------------------ -------------------------------------------------------------------------------------------------------------------------------------------------- --------------------------------------------------------------------------------------------------------------------------------------
  RNF-01            Seguridad          Validar JWT y permisos en la API; rechazar solicitudes sin autorización.                                                                           Comprobado mediante pruebas de acceso.

  RNF-02            Integración        Centralizar las solicitudes de negocio del frontend en API Gateway mediante VITE_API_URL. Las operaciones de identidad se comunican con Cognito.   Revisado en código y configuración reportada.

  RNF-03            Confidencialidad   Usar HTTPS en los accesos públicos y mantener secretos fuera del código versionado.                                                                Parcial: el tramo Gateway--EC2 utiliza HTTP; no se certifica una auditoría completa de secretos.

  RNF-04            Integridad         Mantener relaciones y transacciones de compras, pagos y stock en PostgreSQL.                                                                       Comprobado en los flujos de compra ensayados.

  RNF-05            Idempotencia       Evitar duplicar pagos y registros ante reintentos; identificar eventos por event_id.                                                               Comprobado en pruebas específicas; no garantiza entrega exactly-once de extremo a extremo.

  RNF-06            Desacoplamiento    Separar validación, pago y registro en grupos Kafka independientes; distribuir informes mediante SNS y SQS.                                        Implementado y comprobado.

  RNF-07            Recuperación       Persistir eventos de compra mediante Outbox y permitir reintentos; utilizar DLQ para informes fallidos.                                            Implementado; recuperación integral ante caída prolongada no certificada.

  RNF-08            Observabilidad     Consultar eventos en Kafka UI, logs en DynamoDB y ejecución de Lambdas en CloudWatch.                                                              Comprobado.

  RNF-09            Rendimiento        Procesar compras de manera asíncrona sin bloquear la interfaz durante todo el flujo.                                                               En pruebas observadas, los tres eventos de una compra se publicaron en aproximadamente seis segundos; no es una garantía bajo carga.

  RNF-10            Mantenibilidad     Separar responsabilidades por componentes y mantener cuatro repositorios versionados.                                                              Implementado; diagramas C4 pendientes de incorporación.

  RNF-11            Despliegue         Automatizar despliegues del backend, Lambdas y consumers con GitHub Actions y del frontend con Vercel.                                             Despliegues exitosos comprobados.

  RNF-12            Disponibilidad     Mantener servicios operativos durante la demostración y documentar dependencias.                                                                   Comprobado durante pruebas; sin alta disponibilidad garantizada debido al único broker y al entorno AWS Academy.

  RNF-13            Usabilidad         Presentar navegación y operaciones acordes al rol, con estados de compra y mensajes de error.                                                      Validación funcional reportada; sin estudio formal de usabilidad.

  RNF-14            Escalabilidad      Permitir separación de consumidores y procesamiento mediante particiones Kafka.                                                                    Tres particiones implementadas; sin pruebas de carga ni escalamiento automático certificado.
  ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------

## 4. Trazabilidad con la evaluación

  --------------------------------------------------------------------------------------------------------------------------
  Bloque de la pauta                               Requerimientos asociados
  ------------------------------------------------ -------------------------------------------------------------------------
  Frontend, API Gateway, Cognito y EC2             RF-01 a RF-13; RNF-01 a RNF-04

  SNS, SQS, Lambdas de informes y Supabase         RF-18 y RF-19; RNF-04, RNF-06 y RNF-07

  Kafka, consumers, Lambdas de compra y DynamoDB   RF-13 a RF-17, RF-20 y RF-21; RNF-04 a RNF-09, RNF-14

  CI/CD y repositorios                             RNF-10 y RNF-11

  Contexto y arquitectura                          Todos los RF y RNF, complementados por historias, flujos y diagramas C4
  --------------------------------------------------------------------------------------------------------------------------

## 5. Restricciones y criterios de cierre

-   Los pagos son simulados y los comprobantes no tienen validez tributaria.
-   El entorno académico utiliza un único broker Kafka, sin replicación entre brokers.
-   La comunicación interna entre API Gateway y EC2 utiliza HTTP; es una mejora de seguridad pendiente.
-   No se garantiza entrega de correos a destinatarios arbitrarios: la configuración de Resend utilizada corresponde al entorno de pruebas.
-   La notificación de inventario se publica después del commit; no dispone del mismo mecanismo persistente Outbox que las compras.
-   No se han certificado pruebas de carga, recuperación ante desastres ni cobertura exhaustiva de todas las funcionalidades.

El cierre académico requiere demostrar los flujos principales, conservar evidencia de los despliegues y pruebas, y completar la documentación de arquitectura solicitada. Los identificadores RF y RNF de este documento servirán como referencia para las historias de usuario y los casos de uso posteriores.
