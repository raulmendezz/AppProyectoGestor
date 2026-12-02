# Seguridad y protección de datos

## Datos tratados

El modelo almacena datos identificativos, de contacto y profesionales del profesor; las cuentas incluyen username, hash de contraseña, rol y vinculación opcional con profesor.

Las solicitudes incluyen fecha, estado, tipo lectivo y motivo opcional. Los fichajes contienen profesor y horas de entrada y salida. El motivo es texto libre y debe limitarse a la información necesaria para la gestión.

## Matriz de permisos

| Recurso u operación | ADMIN | PROFESOR |
|---|---|---|
| Login | Público | Público |
| Perfil propio y cambio de credenciales | Sí | Sí |
| Bloqueos y configuración | Lectura y escritura | Lectura |
| Profesores, grupos, horarios y consulta de sesiones | Sí | No |
| Importación XML | Sí | No |
| Listar y consultar solicitudes | Todas | Solo propias |
| Crear solicitudes | Para profesor indicado | Siempre para su profesor asociado |
| Modificar o borrar solicitudes | Sí, incluidas resueltas | Solo propias pendientes |
| Aprobar o rechazar mediante PATCH | Sí, únicamente pendientes | No |
| Fichaje actual, entrada y salida | No | Solo propios |

Dirección y administración técnica comparten `ADMIN`. No se implementan perfiles más detallados.

## Autenticación y tokens

La API usa JWT firmados con HS256 y enviados como Bearer. La duración predeterminada es de 60 minutos, configurable mediante `JWT_EXPIRACION_MINUTOS`.

El token incluye username como sujeto, roles y un sello HMAC de vigencia. El servidor comprueba firma, expiración y correspondencia del sello con la cuenta actual. Al cambiar credenciales se genera un hash nuevo y los tokens anteriores de esa cuenta dejan de servir, también en otros clientes.

El JWT no contiene la contraseña ni su hash BCrypt. No hay endpoint de renovación de token. Las sesiones de los clientes se mantienen en memoria y requieren un nuevo login cuando el token deja de ser válido.

No requieren autenticación `/api/auth/login`, Swagger UI, `/v3/api-docs/**` y `/error`. Los recursos de negocio sí la requieren. La API devuelve `401` por falta de autenticación y `403` por falta de permisos.

La API configura sesiones HTTP sin estado y deshabilita CSRF para este uso con Bearer.

## Contraseñas y cambios de cuenta

Las contraseñas se almacenan como **hash BCrypt**, no como cifrado reversible. El cambio propio exige la contraseña actual y conserva el ID, el rol y el profesor vinculado.

- Username: no vacío, máximo 50 caracteres y sin espacios en los extremos.
- Nueva contraseña: no vacía ni formada solo por espacios; máximo 72 bytes UTF-8.
- Un nombre ocupado produce conflicto.
- El cambio es transaccional y requiere indicar un cambio de nombre o enviar una contraseña nueva.
- No se incluyen recuperación de contraseña, MFA ni administración de altas de cuentas desde la interfaz.

Las cuentas iniciales solo se crean si no hay usuarios. Cambiar `ADMIN1_PASSWORD` o `USER1_PASSWORD` no restablece cuentas existentes.

## Configuración y almacenamiento local

`JWT_SECRET`, `ADMIN1_PASSWORD` y `USER1_PASSWORD` son obligatorias en la configuración actual, incluso cuando ya existen cuentas. Las variables `DB_*` permiten sustituir los valores locales de reserva de la conexión: localhost, usuario root y contraseña vacía.

Los clientes guardan la URL del servidor, sin guardar contraseñas en ese ajuste. Flutter usa SharedPreferences y WPF `%LOCALAPPDATA%/AppEscritorioGestor/ajustes.json`.

## Minimización y errores

`/api/auth/me` devuelve el perfil propio mediante DTO. Los endpoints de profesores devuelven un resumen con ID, nombre, apellidos, departamento y especialidad; las relaciones serializadas omiten varios campos personales. Las solicitudes se filtran por propietario en el servidor.

El manejador de errores devuelve un formato común. Los fallos internos se registran en el servidor y se muestran al cliente con un mensaje genérico.

## Importación y coherencia

El lector XML deshabilita DOCTYPE, entidades externas y acceso externo a DTD o esquemas. Valida estructura, campos y DNI duplicados antes de insertar dentro de una transacción.

El fichaje se protege mediante autorización exclusiva para PROFESOR y bloqueo transaccional por profesor. Las horas las asigna el servidor.

## Situación del despliegue y datos de prueba

Las URL de reserva utilizan HTTP local; Android permite tráfico sin TLS. El código no aporta una configuración de despliegue HTTPS. Para un uso real con datos personales quedan por preparar el transporte seguro, las copias de seguridad, la retención de datos y el control de acceso al entorno.

Para la demostración usamos una base aislada con cuentas de prueba y el XML de ejemplo.

La aplicación no incorpora auditoría de accesos o cambios ni conservación de las solicitudes anuladas. Estos mecanismos siguen pendientes, junto con la validación del procedimiento de protección de datos del centro.

## Publicación y privacidad

En la presentación aparecen los nombres de pila del equipo. Los ejemplos usan datos ficticios. MkDocs también copia archivos que se añadan a `docs/`, así que dejamos fuera el enunciado original, las capturas con datos y los volcados de la base. Antes de publicar, revisamos las páginas generadas y su índice de búsqueda.

Si también se hace público el repositorio de código, revisar sus ramas e historial, incluidos los metadatos de autor. Si alguna credencial presente en un commit se ha reutilizado fuera de pruebas, revocarla o rotarla antes de publicar. [Guía de GitHub sobre datos sensibles en el historial](https://docs.github.com/en/authentication/keeping-your-account-and-data-secure/removing-sensitive-data-from-a-repository)
