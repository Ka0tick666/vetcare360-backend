# VetCare360 — Contexto y problemática

**Asignatura:** Desarrollo Cloud Native I — DSY1107, sección 004D  
**Evaluación:** Evaluación Parcial 5  
**Institución:** Duoc UC

## 1. Introducción y contexto

VetCare360 es una plataforma web de gestión veterinaria desarrollada como proyecto académico. Su propósito es centralizar la administración de mascotas, citas médicas, usuarios, inventario y compras de productos veterinarios mediante una arquitectura basada en servicios cloud.

El caso de estudio considera una organización veterinaria que necesita coordinar las actividades administrativas, la atención de mascotas y la venta de productos. Para ello se contemplan tres perfiles: administrador, veterinario y cliente, cada uno con responsabilidades y permisos diferenciados.

## 2. Levantamiento del problema

En el escenario planteado, gestionar la información clínica y comercial mediante herramientas separadas puede dificultar el acceso a datos actualizados, el seguimiento de las citas y el control de existencias. Asimismo, procesar las compras sin mecanismos de validación y trazabilidad puede generar inconsistencias entre los pedidos, los pagos y el inventario.

La organización necesita una solución centralizada que permita controlar el acceso a la información, registrar las operaciones y comunicar los cambios relevantes de inventario. Estas necesidades corresponden al caso académico planteado y no a resultados de una investigación de campo en una clínica real.

## 3. Necesidades identificadas

- Centralizar la información de mascotas, citas, productos y compras.
- Diferenciar las operaciones permitidas según el rol del usuario.
- Permitir que los clientes consulten sus mascotas, citas e historial de compras.
- Validar las existencias antes de completar una compra y evitar descuentos duplicados de stock.
- Registrar los eventos del procesamiento de compras para facilitar su seguimiento.
- Automatizar el registro de informes y el envío de notificaciones por cambios de inventario.
- Facilitar la actualización de los componentes mediante procesos automatizados de integración y despliegue.

## 4. Solución propuesta

VetCare360 implementa una interfaz web desarrollada con React y TypeScript, desplegada en Vercel. Las solicitudes a la API de negocio se realizan mediante Amazon API Gateway, mientras que Amazon Cognito administra la autenticación y los perfiles de acceso.

La API REST utiliza Spring Boot y se ejecuta en una instancia Amazon EC2. Los datos relacionales se almacenan en PostgreSQL mediante Supabase. Las compras se procesan de forma asíncrona mediante Apache Kafka, consumers Node.js y funciones AWS Lambda. Los eventos de compra se registran en Amazon DynamoDB.

Para las notificaciones de inventario se utiliza Amazon SNS, dos colas Amazon SQS y funciones Lambda encargadas del registro de informes y del envío de notificaciones mediante Resend. Los componentes de software se mantienen en cuatro repositorios Git y cuentan con mecanismos de despliegue automatizado.

## 5. Objetivo general

Desarrollar una plataforma web de gestión veterinaria basada en una arquitectura Cloud Native que centralice las operaciones clínicas y comerciales, controle el acceso según el perfil del usuario y permita procesar compras y notificaciones mediante servicios distribuidos.

## 6. Objetivos específicos

1. Implementar autenticación y autorización mediante Amazon Cognito y validación de tokens JWT.
2. Desarrollar módulos de gestión de mascotas, citas, usuarios, perfiles e inventario con permisos diferenciados.
3. Integrar el frontend con una API REST a través de Amazon API Gateway.
4. Implementar un flujo de compras con validación de inventario, procesamiento de pagos simulados, actualización de existencias y generación de boletas internas.
5. Registrar los eventos de compra mediante Kafka, consumers Node.js, AWS Lambda y DynamoDB.
6. Automatizar el registro de informes y las notificaciones de inventario mediante SNS, SQS, Lambda y Resend.
7. Automatizar la integración y el despliegue de los componentes mediante GitHub Actions y Vercel.
8. Documentar la arquitectura y las responsabilidades de sus componentes mediante diagramas C4.

## 7. Alcance del proyecto

| Módulo | Alcance |
| --- | --- |
| Identidad | Inicio de sesión, autorización por roles y gestión del perfil. |
| Gestión clínica | Registro y edición de mascotas, gestión de citas y consulta de información según permisos. |
| Administración | Consulta de usuarios y gestión de productos según los permisos asignados. |
| Compras | Catálogo, carrito, validación de stock, pago simulado, historial y boleta interna. |
| Eventos | Publicación y consumo de eventos de compra, procesamiento asíncrono y registro en DynamoDB. |
| Notificaciones | Registro de informes y envío automático de correos asociados a cambios de inventario. |
| Despliegue | Frontend en Vercel, API y Kafka/consumers en EC2, funciones Lambda y CI/CD. |

## 8. Limitaciones y exclusiones

- Los pagos son simulados; no se realizan cobros reales ni se integra una pasarela bancaria.
- Las boletas son comprobantes internos de la aplicación, no documentos tributarios electrónicos autorizados por el SII.
- Kafka funciona con un único broker y factor de replicación 1; no se garantiza alta disponibilidad ante la caída de ese broker.
- La comunicación pública del frontend con API Gateway utiliza HTTPS, pero la integración entre API Gateway y EC2 utiliza HTTP. El cifrado de extremo a extremo queda como mejora futura.
- El envío de correos está sujeto a las restricciones del servicio Resend y de la configuración académica utilizada.
- No se ha acreditado capacidad para operar bajo cargas de producción ni se han establecido acuerdos de nivel de servicio.
- El entorno AWS Academy depende de la disponibilidad y duración del laboratorio.

## 9. Beneficios esperados

La solución busca facilitar el acceso organizado a la información veterinaria, reducir inconsistencias en el procesamiento de compras, mejorar la trazabilidad de las operaciones y disminuir las tareas manuales asociadas a las notificaciones de inventario.

La separación de responsabilidades entre servicios y la automatización del despliegue favorecen el mantenimiento y la evolución del sistema. Estos beneficios son objetivos de diseño y no representan mejoras cuantificadas en una organización real.

## 10. Conclusión

VetCare360 aborda las necesidades del caso de estudio mediante una plataforma que integra gestión veterinaria, operaciones comerciales y procesamiento de eventos. El proyecto permite aplicar conceptos de arquitectura Cloud Native, seguridad, mensajería asíncrona, persistencia relacional y NoSQL, y automatización de despliegues en un entorno académico.
