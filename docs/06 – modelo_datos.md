# Modelo de datos

## Entidades y relaciones

El modelo JPA contiene **ocho entidades**. La base de datos predeterminada se llama `gestion_digital_permisos`.

```mermaid
erDiagram
    PROFESORES ||--o{ GRUPOS_ALUMNADO : asociado
    PROFESORES ||--o{ SESIONES_HORARIO : imparte
    GRUPOS_ALUMNADO ||--o{ SESIONES_HORARIO : contiene
    PROFESORES ||--o{ MOSCOSOS_SOLICITUDES : solicita
    PROFESORES o|--o| USUARIOS : vinculado
    PROFESORES ||--o{ FICHAJES : registra
    PROFESORES {
        bigint id_profesor PK
        varchar dni UK
        varchar nombre
        varchar apellidos
    }
    GRUPOS_ALUMNADO {
        varchar cod_grupo PK
        bigint id_profesor FK
    }
    SESIONES_HORARIO {
        bigint id_sesion PK
        varchar cod_grupo FK
        bigint id_profesor FK
        time hora_inicio
        time hora_fin
        varchar dia_semana
    }
    MOSCOSOS_SOLICITUDES {
        bigint id_solicitud PK
        bigint id_profesor FK
        date fecha
        varchar estado
        varchar tipo_lectivo
        varchar motivo
    }
    USUARIOS {
        bigint id_usuario PK
        varchar username UK
        varchar password
        varchar rol
        bigint id_profesor FK
    }
    FICHAJES {
        bigint id_fichaje PK
        bigint id_profesor FK
        datetime entrada
        datetime salida
    }
    BLOQUEOS_CALENDARIO {
        bigint id PK
        date fecha_inicio
        date fecha_fin
        varchar tipo
    }
    CONFIGURACION {
        varchar clave PK
        varchar valor
    }
```

Cada grupo, sesión, solicitud y fichaje pertenece a un profesor. Cada sesión pertenece también a un grupo. La cuenta puede no tener profesor; un profesor puede tener como máximo una cuenta vinculada. El administrador inicial no tiene profesor asociado.

El diagrama resume claves y campos relevantes. La tabla siguiente completa los datos del profesor. `PK` identifica una clave primaria, `FK` una clave externa y `UK` un valor único; `usuarios.id_profesor` es además único y opcional. El motivo y la salida del fichaje también son opcionales.

## Tablas

| Tabla | Clave primaria | Datos principales |
|---|---|---|
| `profesores` | `id_profesor`, autogenerada | Nombre, apellidos, DNI único, CP, localidad, teléfono, dirección, cuerpo, especialidad y departamento |
| `grupos_alumnado` | `cod_grupo`, texto de hasta 30 caracteres | `id_profesor` obligatorio |
| `sesiones_horario` | `id_sesion`, autogenerada | Grupo, profesor, hora de inicio, hora final y día de la semana |
| `moscosos_solicitudes` | `id_solicitud`, autogenerada | Profesor, fecha del permiso, estado, tipo lectivo y motivo opcional |
| `bloqueos_calendario` | `id`, autogenerada | Fecha inicial, final y tipo descriptivo |
| `configuracion` | `clave`, texto de hasta 60 caracteres | `valor`, texto de hasta 100 caracteres |
| `usuarios` | `id_usuario`, autogenerada | Username único, hash de contraseña, rol y profesor opcional con unicidad |
| `fichajes` | `id_fichaje`, autogenerada | Profesor, entrada obligatoria y salida nullable |

## Enumerados y formatos

| Concepto | Valores o formato |
|---|---|
| `EstadoSolicitud` | `PENDIENTE`, `APROBADA`, `RECHAZADA` |
| `TipoLectivo` | `LECTIVO`, `NO_LECTIVO` |
| `DiaSemana` | `LUNES`, `MARTES`, `MIERCOLES`, `JUEVES`, `VIERNES` |
| `Rol` | `ADMIN`, `PROFESOR` |
| Fechas de permisos y bloqueos | `LocalDate`; JSON `yyyy-MM-dd` |
| Horas de sesiones | `LocalTime` |
| Entrada y salida | `Instant`; JSON de instante UTC con sufijo `Z` |

El motivo de la solicitud es nullable y admite hasta 200 caracteres. La API lo conserva si un `PUT` omite el campo o envía `null`; una cadena vacía lo borra. Flutter todavía no lo representa en su modelo.

Un fichaje con `salida = null` permanece abierto aunque se cierre la aplicación o cambie el día. Se permiten varios intervalos cerrados por jornada.

## Integridad y reglas

- DNI y username tienen unicidad en sus tablas; `usuarios.id_profesor` también es único.
- Las claves externas mantienen las relaciones con profesores y grupos.
- El SQL incluye comprobaciones para el orden de fechas de los bloqueos, el orden de horas de las sesiones y los valores del tipo lectivo.
- La prevención de solicitudes repetidas, los solapes y la capacidad diaria se comprueban en servicios; no hay una restricción única de profesor y fecha en el SQL.
- `fichajes` tiene el índice `idx_fichajes_profesor_salida`. La exclusión de dos fichajes abiertos se aplica bloqueando la fila del profesor dentro de la transacción, sin una restricción única equivalente en la tabla.
- No se configura borrado en cascada para eliminar el historial de un profesor.

## Parámetros y datos iniciales

`ConfiguracionService` crea `capacidad_diaria = "5"` si la clave falta. Representa el máximo de solicitudes aprobadas para una misma fecha, sin separar tipos lectivos.

`DataSeeder` crea las cuentas de ejemplo únicamente si `usuarios` está vacía. Vincula la cuenta PROFESOR al profesor con ID 1 si existe; si no existe, crea un profesor ficticio y vincula la cuenta a ese registro. No actualiza las cuentas existentes al reiniciar.

## SQL de instalación y esquema JPA

El archivo `apiProyecto/database/gestion_digital_permisos.sql` contiene siete tablas, incluida `fichajes` y la columna `motivo`. **No incluye la tabla `configuracion`**, que pertenece al modelo JPA y se crea con `spring.jpa.hibernate.ddl-auto=update`; su valor inicial se inserta desde el servicio.

Las instrucciones `CREATE TABLE IF NOT EXISTS` no migran tablas existentes. Hibernate intenta actualizar el esquema, pero no debe suponerse que corrija restricciones antiguas. El esquema efectivamente instalado debe revisarse por separado.

Una instalación antigua puede conservar `NO LECTIVO`, incompatible con el enum actual `NO_LECTIVO`. La propuesta de revisión está en `apiProyecto/database/revision_tipo_lectivo.txt`; no es una migración ejecutada.

## Datos todavía no modelados

No existen campos para curso, fecha de presentación, saldo de días, fecha o autor de resolución, motivo de denegación, plan de actividades ni historial de estados. Tampoco existe un estado ANULADA: anular una pendiente elimina su fila.
