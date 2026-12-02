# Modelo de datos

## Entidades y relaciones

La base de datos `gestion_digital_permisos` contiene ocho tablas, comprobadas en phpMyAdmin.

![Relaciones principales del modelo](assets/modelo.svg)

*Esquema simplificado de las relaciones del modelo JPA. No representa todos los atributos.*

## Tablas

| Tabla | Finalidad |
|---|---|
| `profesores` | Datos del profesorado. |
| `usuarios` | Cuenta, hash de contraseña, rol y vínculo opcional con profesor. |
| `moscosos_solicitudes` | Fecha, estado, tipo y motivo del permiso. |
| `bloqueos_calendario` | Intervalos de fechas restringidas. |
| `fichajes` | Entrada y salida por profesor. |
| `grupos_alumnado` | Grupos asociados a profesores. |
| `sesiones_horario` | Sesiones, horas, profesor y grupo. |
| `configuracion` | Parámetros de la aplicación. |

![Ocho tablas en phpMyAdmin](assets/mysql-tablas.png)

La tabla de fichajes permite que entrada y salida pertenezcan al mismo registro. La salida permanece vacía mientras el fichaje está abierto.
