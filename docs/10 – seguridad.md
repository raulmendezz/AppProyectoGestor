# Seguridad y protección de datos

## Autenticación y tokens

Al iniciar sesión, la API comprueba las credenciales y devuelve un JWT. Los clientes lo envían en la cabecera `Authorization: Bearer` de las peticiones protegidas. El servidor valida el token y aplica restricciones por rol.

## Contraseñas y cambios de cuenta

El código utiliza BCrypt para almacenar hashes de contraseñas. El cambio de credenciales exige la contraseña actual y la API comprueba la vigencia de los tokens frente a las credenciales actuales.

## Roles y uso previsto

| Profesor · Flutter | Administrador · WPF |
|---|---|
| Sus permisos, perfil y fichajes. | Gestión de solicitudes, bloqueos y recursos del centro. |

La autorización no depende solamente de ocultar botones: las rutas y los servicios del backend también realizan comprobaciones. La validación negativa completa está pendiente. El reparto de aplicaciones descrito es el alcance de esta entrega, no una certificación de las restricciones de acceso de cada cliente.

## Publicación y privacidad

Utilizamos datos ficticios en las demostraciones. No se incluyen contraseñas, tokens ni datos reales del profesorado en las evidencias. La API se utiliza en un entorno local de pruebas; faltan HTTPS y una revisión de seguridad antes de un despliegue real.
