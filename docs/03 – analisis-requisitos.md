# Análisis de requisitos

## Requisitos funcionales y cobertura

| ID | Requisito | Estado en el código |
|---|---|---|
| RF01 | Iniciar sesión y consultar el perfil según el rol | Implementado en API, Flutter y WPF |
| RF02 | Cambiar el usuario y la contraseña propios | Implementado en los dos clientes y la API |
| RF03 | Crear y consultar solicitudes propias; anular las pendientes | Implementado; la consulta incluye todos sus estados y la anulación elimina el registro |
| RF04 | Resolver solicitudes y consultar las resueltas | API y WPF, solo ADMIN |
| RF05 | Registrar un motivo opcional al solicitar | API y WPF, máximo 200 caracteres; pendiente en Flutter |
| RF06 | Consultar bloqueos y mantener el calendario | Consulta en ambos clientes; mantenimiento en API y WPF |
| RF07 | Aplicar una capacidad máxima de aprobaciones por fecha | API; valor inicial 5, configurable |
| RF08 | Gestionar profesores, grupos y horarios | CRUD en la API; sin pantallas dedicadas en los clientes |
| RF09 | Importar profesorado desde XML | API, solo ADMIN, operación completa o nada |
| RF10 | Registrar entradas y salidas del profesor | API y ambos clientes |
| RF11 | Configurar la dirección del servidor | Implementado en ambos clientes, con almacenamiento local |
| RF12 | Consultar avisos de resoluciones y bloqueos próximos | Flutter; se obtienen al cargar o actualizar la pantalla |
| RF13 | Consultar saldo personal y cupos por curso | Pendiente |
| RF14 | Registrar motivación de la resolución y auditoría de cambios | Pendiente |
| RF15 | Importar grupos/horarios y exportar informes | Pendiente; existe un resumen de sesiones por día en la API |

## Requisitos no funcionales

| Requisito | Mecanismo o situación actual |
|---|---|
| Autorización por perfil y propietario | Spring Security y comprobaciones de propiedad en el servicio de solicitudes |
| Protección de contraseñas | Hash BCrypt y comprobación de la contraseña actual al cambiar credenciales |
| Coherencia del fichaje entre clientes | Persistencia central y bloqueo transaccional por profesor |
| Gestión comprensible de fallos | Errores JSON y mensajes de conexión; tiempo de espera de 10 segundos en los clientes |
| Interfaz en español | Textos de las aplicaciones y localización de fechas |
| Uso en pantallas pequeñas | Desplazamiento y estados de carga, error y vacío en Flutter |
| Datos para demostraciones | Profesor inicial y XML de ejemplo con datos ficticios |
| Calidad y validación | Plan manual documentado; sin batería automatizada de negocio incluida |

## Perfiles

`PROFESOR` consulta sus solicitudes y su perfil, solicita días, elimina pendientes y registra sus fichajes. `ADMIN` gestiona los recursos del centro y resuelve solicitudes. Ambos pueden leer bloqueos y configuración y cambiar sus propias credenciales. El fichaje es exclusivo de `PROFESOR`.

## Reglas de negocio implementadas

Los números 3.x se conservan como identificadores internos de la documentación anterior.

| Regla | Comprobación real | Lugar |
|---|---|---|
| 3.1 | No crear ni actualizar una solicitud en una fecha incluida en un bloqueo, con ambos extremos incluidos | `MoscosoSolicitudService.validarSolicitud` |
| 3.2 | No repetir profesor y fecha, independientemente del estado de la solicitud existente | `MoscosoSolicitudService.validarSolicitud` |
| 3.4 | No solapar sesiones del mismo profesor en el mismo día; inicio anterior al fin | `SesionHorarioService` |
| 3.5 | No aprobar cuando ya se ha alcanzado la capacidad diaria; también se comprueba al mover una aprobada a otra fecha | `MoscosoSolicitudService` |
| 3.6 | Resolver únicamente solicitudes pendientes, pasando a APROBADA o RECHAZADA | `MoscosoSolicitudService.cambiarEstado` |
| Propiedad | El profesor solo accede a sus solicitudes y solo edita o elimina las pendientes | Servicio de solicitudes |
| Alta | El servidor fuerza PENDIENTE e impide enviar un identificador al crear; para PROFESOR toma el propietario del token | Servicio de solicitudes |
| Bloqueos | La fecha inicial no puede ser posterior a la final | `BloqueoCalendarioService` |
| Capacidad | `capacidad_diaria` debe ser un entero mayor o igual que cero | `ConfiguracionService` |
| Fichaje | Una sola entrada abierta; salida solo con entrada; las horas proceden del servidor | `FichajeService` |

Las restricciones de fines de semana, fechas anteriores a hoy y selección hasta un año están en los formularios de los clientes. La API no aplica esas restricciones de fecha. Tampoco aplica todavía el conjunto completo de plazos, saldos y límites personales previsto inicialmente.

Crear un bloqueo no modifica las solicitudes ya existentes. La resolución comprueba estado y capacidad, sin volver a comprobar si después se añadió un bloqueo para esa fecha.

## Cobertura de las reglas del enunciado

La tabla sigue los apartados 3 a 6 del enunciado del Proyecto Intermodular. Las condiciones descritas son las del encargo académico. La implantación en un centro requiere validar su interpretación y los datos de cada curso.

| Regla del enunciado | Estado y decisión pendiente |
|---|---|
| Cupo anual de hasta seis días, tres lectivos y tres no lectivos, del 1 de septiembre al 31 de julio. El saldo no pasa al curso siguiente. | **Pendiente.** El sistema registra el tipo de la solicitud. Faltan curso, saldo por tipo y criterio de consumo para distinguir días solicitados, aprobados y disfrutados. |
| Proporcionalidad según la duración de los nombramientos, conservando el saldo pendiente entre nombramientos del mismo curso. | **Pendiente.** Faltan datos de nombramientos y un criterio validado de cómputo y redondeo. |
| Antelación de siete días naturales a un mes, con revisión de circunstancias excepcionales. | **Pendiente.** Los clientes ofrecen un intervalo de selección distinto y falta la fecha de presentación. Queda por diseñar cómo se registra y revisa una excepción. |
| Resolución expresa, denegación motivada y silencio negativo. | **Parcial.** Dirección resuelve pendientes en WPF y el estado pendiente nunca se contabiliza como aprobado. Faltan la motivación de la denegación y la gestión del silencio. El motivo opcional del formulario pertenece a la solicitud del docente. |
| Fechas restringidas al inicio y final del curso, alrededor de Navidad, Pascua y fiestas locales, durante evaluaciones y entre las evaluaciones finales. | **Parcial.** ADMIN puede definir intervalos de bloqueo. Faltan el calendario lectivo por curso, el cálculo de las ventanas de siete días lectivos y la comprobación al resolver una solicitud previa al bloqueo. |
| Evitar permisos en días lectivos consecutivos, considerando viernes y lunes consecutivos. | **Pendiente.** El servidor comprueba duplicados de una misma fecha. Falta comparar fechas lectivas consecutivas entre solicitudes y permisos autorizados. |
| Límite de docentes por día lectivo según la plantilla. El enunciado fija un cupo de 1 hasta 20 docentes, uno más por cada tramo de 20 hasta 200, y 11 por encima de 200. | **Parcial.** La API aplica una capacidad diaria global configurable, con valor inicial 5, a todas las aprobaciones. Faltan el cálculo a partir de la plantilla y la aplicación específica a días lectivos. |
| Reparto proporcional entre turnos y prioridad para quien todavía no ha disfrutado permisos. | **Pendiente.** Hay que modelar los turnos y documentar el criterio de redondeo y las prioridades que acuerde el centro. |
| Autorización humana condicionada al servicio y tramitación de solicitudes de dirección ante la Dirección Territorial. | **Parcial.** ADMIN revisa y resuelve en WPF. Quedan por definir el perfil de gestión diferenciado y el flujo territorial. |
| Plan de actividades para el alumnado. | **Pendiente.** Hay que acordar qué dato acredita su entrega y en qué punto se comprueba. |

El fichaje compartido amplía la aplicación. La importación se puede demostrar con profesorado ficticio, mientras que la carga de grupos y horarios, los informes por turno y saldo y la trazabilidad de cambios forman parte de los entregables pendientes. El [plan de pruebas](09%20%E2%80%93%20pruebas.md#pruebas-de-reglas-pendientes-del-enunciado) recoge los casos que habrá que ejecutar al completar esas reglas.

## Casos de uso

| Caso | Actor | Secuencia y resultado |
|---|---|---|
| CU01 · Pedir día | Profesor | Entrar, elegir fecha y enviar; la API valida y devuelve la solicitud pendiente |
| CU02 · Anular pendiente | Profesor | Confirmar anulación; se elimina la solicitud propia y se actualiza la lista |
| CU03 · Resolver | ADMIN en WPF o API | Revisar pendiente, ajustar tipo si procede y aprobar o rechazar; se guarda el estado final |
| CU04 · Mantener bloqueo | ADMIN en WPF o API | Definir intervalo y tipo, guardar, modificar o eliminar |
| CU05 · Cambiar credenciales | Cualquier rol | Indicar contraseña actual y cambios; al guardar debe volver a iniciar sesión |
| CU06 · Registrar jornada | Profesor | Consultar estado, fichar y desfichar; puede usar clientes diferentes |
| CU07 · Importar profesores | ADMIN en API | Enviar XML; todos los registros se guardan o se rechaza la carga completa |
| CU08 · Mantener datos del centro | ADMIN en API | Crear, consultar, actualizar y eliminar profesores, grupos y sesiones respetando sus relaciones |

## Criterios de aceptación

- Un profesor no obtiene datos de solicitudes ajenas y no resuelve solicitudes.
- Una fecha bloqueada o una segunda solicitud para el mismo profesor y fecha produce `409`.
- La resolución solo cambia una pendiente y respeta la capacidad al aprobar.
- Un cambio de credenciales válido conserva rol y profesor e invalida los tokens anteriores.
- Una entrada abierta en un cliente se recupera desde el otro al actualizar.
- Un XML con DNI duplicado no inserta parcialmente los demás profesores.
- Un fallo de red muestra un mensaje y permite recuperar el estado; el fichaje exige consultarlo antes de otro envío.

Estos criterios se concretan en los casos del [plan de pruebas](09%20%E2%80%93%20pruebas.md); su presencia en esta lista no implica que se hayan ejecutado.

## Relación entre requisitos y pruebas

| Requisito | Caso de uso | Pruebas previstas |
|---|---|---|
| RF01 · Acceso y perfil | Acceso común a los casos | P01–P04, P36 |
| RF02 · Credenciales | CU05 | P19–P21 |
| RF03 · Solicitudes propias | CU01, CU02 | P04–P10 |
| RF04 · Resolución | CU03 | P03, P11, P12, P18, P39 |
| RF05 · Motivo | CU01, CU03 | P16, P17, P39 |
| RF06 · Calendario y bloqueos | CU04 y consulta común | P07, P09, P14, P33 |
| RF07 · Capacidad | CU03 y configuración técnica | P12, P13 |
| RF08 · Datos del centro | CU08 | P03, P15, P35 |
| RF09 · Importación XML | CU07 | P28–P31 |
| RF10 · Fichaje | CU06 | P22–P27, P34 |
| RF11 · Servidor | Configuración común | P32, P37 |
| RF12 · Avisos | Consulta en Flutter | P33, P38 |
| RF13–RF15 · Funciones pendientes | Por definir al concretar su alcance | Se añadirán criterios específicos antes de implementarlas |

Las pruebas de capacidad y duplicados describen operaciones secuenciales. Los [escenarios simultáneos](09%20%E2%80%93%20pruebas.md#escenarios-pendientes-de-robustez) figuran en el plan de pruebas. El [mapa de código](08%20%E2%80%93%20desarrollo.md#mapa-de-codigo-por-funcion) enlaza estos requisitos con los componentes y los manuales.
