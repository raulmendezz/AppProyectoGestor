# Fichaje real del profesor (tarea #9)

## Funcionamiento acordado

Inicio conserva el saludo y las secciones existentes. Añade un reloj y, para el
profesor conectado, un botón **Fichar** que pasa a **Desfichar** cuando la API confirma
la entrada. Al registrar la salida vuelve a **Fichar**. Inicio se puede desplazar en
pantallas pequeñas para mantener accesibles todas sus opciones.

- Cada registro pertenece al profesor enlazado al usuario del token.
- Las horas las pone la API; el móvil no decide cuándo ocurrió una entrada o salida.
- Solo puede existir un intervalo abierto por profesor.
- Se pueden registrar varios intervalos en un mismo día.
- Cerrar sesión, cerrar la app o cambiar de día no cierra un fichaje abierto.
- Al abrir Inicio y al volver del segundo plano se consulta el estado guardado.
- El botón de actualizar permite consultar cambios hechos desde otro dispositivo.
- El administrador ve el reloj, sin botón de fichaje.

Se guardan todos los intervalos cerrados. Esta entrega no añade una pantalla de
historial ni informes. Tampoco añade reglas de horarios, calendario,
geolocalización o duración de la jornada.

El escritorio WPF incorpora también reloj y fichaje en Inicio. Utiliza los mismos
endpoints y registros que Flutter: se puede registrar la entrada desde un cliente
y la salida desde el otro con la misma cuenta. WPF consulta el estado al entrar
en Inicio y al volver a activar la ventana; el botón de actualizar permite refrescarlo
manualmente. La guía está en `AppEscritorioWPF/README.md`.

Si se pierde la conexión al enviar, la app no presupone que el cambio se haya guardado.
Muestra el error y obliga a actualizar el estado antes de permitir un nuevo envío.
Así se puede recuperar una entrada que la API guardó aunque se perdiera la respuesta.

## Tabla nueva y base de datos existente

Se añade `fichajes` con estas columnas:

| Columna | Significado |
|---|---|
| `id_fichaje` | Identificador generado por la base de datos |
| `id_profesor` | Profesor propietario, con clave externa a `profesores` |
| `entrada` | Instante de entrada obligatorio |
| `salida` | Instante de salida; nulo mientras siga abierto |

El último bloque de `database/gestion_digital_permisos.sql` crea esta tabla y su índice.
Las instrucciones anteriores se conservan. No se añaden `DROP`, `TRUNCATE` ni cambios
de las restricciones de las tablas existentes.

No se ha ejecutado el script contra MySQL durante el desarrollo de esta entrega.
Con `spring.jpa.hibernate.ddl-auto=update`, al arrancar esta versión de la API,
Hibernate intentará crear `fichajes` si no existe. Esa será la incorporación de la
tabla a la instalación real: no hace falta borrar la base de datos ni reimportar todo
el SQL. Si la tabla ya existe, se conservan sus registros.

La clave externa conserva la relación con el profesor: no se puede eliminar un
profesor que tenga fichajes sin resolver antes qué hacer con su historial. No se
ha añadido borrado en cascada.

Las horas se representan con `Instant` y se guardan en UTC. Los JSON usan el sufijo
`Z`; Flutter las convierte a la zona local para mostrarlas.

## Reloj y zona horaria del emulador

El reloj de Inicio usa `DateTime.now()`: muestra la hora local del dispositivo donde
se ejecuta Flutter. Si Android está configurado en UTC, mostrará una hora menos que
España peninsular en invierno. Eso no cambia el instante guardado por la API.

En el emulador, abrir **Ajustes → Sistema → Fecha y hora**, desactivar la selección
automática de zona horaria si impide elegirla y seleccionar **Europe/Madrid**
(España, Madrid). Mantener la fecha y hora automáticas. Volver a Flutter; si la
aplicación no recoge la zona nueva, cerrarla y abrirla otra vez.

La zona horaria gestiona el cambio de verano e invierno; no se suma una hora fija
en el código. Referencias: [hora local en Dart](https://api.dart.dev/dart-core/DateTime/DateTime.now.html)
y [ajustes de fecha y zona horaria de Android](https://support.google.com/android/answer/2841106?hl=es).

## Peticiones simultáneas

Entrada y salida se guardan en una transacción. Se bloquea la fila del profesor con
`SELECT * FROM profesores WHERE id_profesor = :id FOR UPDATE` mientras se comprueba
y actualiza su fichaje. Dos peticiones de ese profesor se procesan una después de otra.

La consulta nativa conserva el bloqueo y evita que Hibernate añada `OF p1_0`, una
sintaxis que MariaDB de XAMPP rechaza. No se cambia el dialecto global de la API.

Esas dos operaciones utilizan `READ_COMMITTED` para que la segunda petición vea lo
confirmado por la primera después de esperar el bloqueo. No se cambia el aislamiento
global de la base de datos ni el de los servicios existentes.

Referencias: [FOR UPDATE en MariaDB](https://mariadb.com/docs/server/reference/sql-statements/data-manipulation/selecting-data/for-update)
y [lecturas por nivel de aislamiento en MySQL](https://dev.mysql.com/doc/refman/8.4/en/innodb-transaction-isolation-levels.html).

## Cómo demostrarlo con datos ficticios

1. En una instalación de pruebas, arrancar la versión actualizada de la API y entrar
   en Flutter con un profesor de ejemplo.
2. En Inicio, comprobar el saludo, el reloj y el botón **Fichar**.
3. Pulsar **Fichar**: debe cambiar a **Desfichar** y mostrar la entrada confirmada.
4. Cerrar sesión y volver a entrar: debe seguir apareciendo **Desfichar**.
5. Pulsar **Desfichar**: se guarda la salida en el mismo registro.
6. Consultar `fichajes` en phpMyAdmin para comprobar sus horas y el profesor asociado.
   Se muestran en UTC en la tabla; la app las muestra en hora local.
7. Volver a fichar y salir para comprobar que se crea un segundo registro.
8. Entrar con el administrador: debe ver el reloj, sin poder fichar.

Para explicarlo al profesor: «El móvil pide registrar una entrada o una salida. La API
comprueba quién es el profesor y si ya tiene una entrada abierta. La base guarda las
horas y conserva el registro, así que no se pierde al cerrar la aplicación.»

## Validación automatizada

- `FichajeTest`: permisos, identidad del profesor, horas del servidor, entradas y salidas,
  duplicados, conservación del historial, sesión nueva y cambio de nombre de usuario.
- `FichajeConcurrenciaTest`: dos entradas o dos salidas simultáneas sobre H2, con
  transacciones independientes. Solo una de las dos se admite.
- `FichajeMariaDbCompatibilidadTest`: usa el dialecto MySQL sobre otra base H2 en
  memoria e inspecciona las consultas ejecutadas al entrar y salir. Comprueba que
  conservan `FOR UPDATE` y no incluyen el sufijo incompatible `OF`.
- `FichajesSqlTest`: ejecuta el script real en H2 en modo MySQL, repite su carga y
  comprueba que conserva datos y exige un profesor válido.
- `fichajes_test.dart`: panel de Inicio, reloj, roles, estado recuperado, errores de red,
  peticiones HTTP simuladas y limpieza de datos al cerrar sesión.

Se ejecuta además la regresión anterior de API y Flutter. H2 no sustituye una prueba
de integración con el MySQL real; esa conexión no se ha utilizado en estas pruebas.
