# Pruebas y validación

## Qué hemos comprobado

La documentación se comprobó generando el sitio con `mkdocs build --strict`. El funcionamiento de la aplicación se comprueba por separado, con la API y los dos clientes conectados a la misma base de pruebas.

En una versión anterior anotamos como correctos el inicio de sesión, el envío y la resolución de solicitudes y los bloqueos en WPF. Volveremos a pasar esos casos con la versión actual y a guardar la fecha, los datos de prueba y el resultado.

## Pruebas automatizadas disponibles

- No se incluyen pruebas Java de negocio en `apiProyecto/src/test` ni dependencias de pruebas en el `pom.xml` actual.
- No hay proyecto de pruebas WPF ni carpeta `test` de Flutter.
- Existe `ios/RunnerTests/RunnerTests.swift` con un método `testExample` vacío de la plantilla; no comprueba el arranque ni el proceso de permisos.
- `database/revision_tipo_lectivo.txt` menciona una prueba `TipoLectivoSqlTest`, pero su código y configuración no están presentes en esta copia. Esa referencia no permite acreditar su ejecución actual.

## Preparación de la validación funcional

1. Utilizar una base de datos aislada con datos ficticios y la API configurada.
2. Preparar ADMIN y dos cuentas PROFESOR vinculadas a profesores diferentes para comprobar la propiedad.
3. Disponer de Flutter y WPF conectados al mismo servidor.
4. Anotar versiones, fecha, estado inicial y capacidad diaria.
5. Elegir fechas de prueba y registrar IDs creados, respuesta HTTP y resultado visible.

El arranque inicial solo crea un administrador y una cuenta de profesor. La segunda cuenta debe prepararse como dato de prueba; no existe una pantalla de alta de usuarios.

## Casos de aceptación y regresión

Todos los casos de esta tabla están **pendientes de ejecución en esta revisión**. Los resultados esperados se han obtenido del código.

| ID | Prueba | Resultado esperado |
|---|---|---|
| P01 | Entrar con cada rol y con contraseña incorrecta | Inicio y perfil correctos; credenciales erróneas producen 401 |
| P02 | Acceder a recursos protegidos sin JWT o con JWT caducado | 401 |
| P03 | PROFESOR consulta profesores, grupos, horarios o intenta resolver | 403 |
| P04 | PROFESOR B consulta, modifica o borra la solicitud de A | 403; sus listados no incluyen solicitudes de A |
| P05 | Crear una solicitud válida | 201 y estado PENDIENTE, asociado al profesor autenticado |
| P06 | Crear con `idSolicitud` o datos obligatorios ausentes | 400; no se sobrescribe una solicitud existente |
| P07 | Solicitar un día dentro de un bloqueo, incluidos sus extremos | 409 |
| P08 | Solicitar otra vez la misma fecha, incluso si la anterior está rechazada | 409 |
| P09 | Usar el selector de fechas de cada cliente | Excluye fines de semana, días bloqueados, ya solicitados y fuera del intervalo de selección |
| P10 | Anular una pendiente propia y tratar de anular una resuelta | La pendiente se elimina; la resuelta produce 409 para PROFESOR |
| P11 | Aprobar o rechazar una pendiente y repetir resolución | Primer cambio correcto; segundo intento produce 409 |
| P12 | Alcanzar la capacidad de aprobadas y aprobar otra petición | 409; capacidad cero impide aprobar cualquier solicitud |
| P13 | Actualizar capacidad con entero negativo o texto | 400; un entero no negativo se guarda sin reiniciar |
| P14 | Crear bloqueo con fechas invertidas y editar uno válido | Rango invertido produce 400; los cambios válidos aparecen al recargar |
| P15 | Crear sesiones solapadas y sesiones contiguas del mismo profesor | Solape produce 409; contiguas no se consideran solapadas |
| P16 | Crear motivo en WPF y recargar solicitudes de profesor y ADMIN | Se conserva y se muestra; se valida el máximo de 200 caracteres |
| P17 | Cambiar tipo sin enviar motivo; enviar después motivo vacío por API | El primer PUT conserva el texto; el segundo lo borra |
| P18 | Filtrar por profesor y fecha en WPF y limpiar filtros | Listas y contadores corresponden al filtro |
| P19 | Cambiar credenciales en un cliente con sesión abierta en el otro | Guardado 204, vuelta al login y tokens anteriores rechazados |
| P20 | Cambiar credenciales con contraseña actual errónea, username ocupado o contraseña de más de 72 bytes UTF-8 | 401, 409 o 400 según el caso; sin cambios parciales |
| P21 | Reiniciar API después de renombrar una cuenta | No se recrea el nombre inicial ni se restablece la contraseña |
| P22 | Fichar en Flutter, actualizar WPF y desfichar allí | Se consulta y cierra el mismo intervalo |
| P23 | Doble entrada o salida sin entrada por API | 409 |
| P24 | Enviar dos entradas simultáneas para el mismo profesor | Una se registra y la otra encuentra la entrada abierta |
| P25 | Cerrar sesión o aplicación con entrada abierta y volver | El intervalo permanece abierto y se recupera |
| P26 | Intentar fichaje con ADMIN o PROFESOR sin vinculación | 403 para ADMIN; 409 si falta el profesor |
| P27 | Perder la respuesta de un fichaje después del envío | El cliente exige consultar el estado antes de permitir otro envío |
| P28 | Importar XML válido y repetirlo | Primera carga 201; repetición 409 sin inserciones parciales |
| P29 | XML vacío, malformado, con campos repetidos/desconocidos o DOCTYPE | 400 y ninguna inserción |
| P30 | XML con varios profesores y uno inválido o duplicado | Se rechaza la carga completa |
| P31 | Importar archivo superior al límite o con contenido HTTP incorrecto | 413 o 415 |
| P32 | Cambiar servidor, reiniciar cliente y volver a entrar | URL persistida; cambiar desde Ajustes cierra la sesión |
| P33 | Cargar calendario/avisos sin datos, con red caída y reintentar | Estado vacío diferenciado del error; recuperación al reintentar |
| P34 | Comparar UTC recibido con hora mostrada y cambiar de zona local | Se conserva el instante y cambia su representación local |
| P35 | ADMIN crea, consulta y actualiza un profesor, un grupo y una sesión y los elimina en orden inverso | Operaciones CRUD correctas; los intentos de borrar datos todavía referenciados producen conflicto, sin borrado en cascada |
| P36 | Consultar `/api/auth/me` con ambos roles y el resumen de profesores con ADMIN | Cuenta y rol correctos; profesor inicial nulo para ADMIN; el resumen utiliza `id` y el perfil `idProfesor`, sin contraseña en las respuestas |
| P37 | Guardar una URL inválida o la misma URL desde Ajustes | La inválida se rechaza; la URL actual no provoca cambio ni cierre de sesión |
| P38 | Abrir Avisos con pendientes, resueltas y bloqueos pasados y futuros | PROFESOR ve sus resueltas y bloqueos no finalizados; ADMIN solo ve esos bloqueos; actualizar consulta de nuevo los datos |
| P39 | Enviar PUT solo con motivo; después enviar fecha, estado y tipo válidos e intentar cambiar estado por PUT | El cuerpo incompleto produce 400; el PUT válido conserva el estado guardado aunque el cuerpo indique otro |

## Escenarios pendientes de robustez

- Aprobaciones simultáneas con el último hueco de capacidad: detectar si el recuento permite superar el límite y definir una solución transaccional.
- Creaciones simultáneas del mismo profesor y fecha: el SQL no incluye una restricción única que respalde la comprobación del servicio.
- Crear un bloqueo sobre una solicitud existente: actualmente no se modifica la solicitud y resolver no vuelve a validar el bloqueo.
- Fallo al cargar bloqueos o solicitudes antes de pedir un día: comprobar especialmente WPF, donde el calendario solo aplica sus restricciones después de una carga correcta y el botón de envío no exige que esa carga haya terminado.
- Revisar el esquema real de una instalación antigua con `NO LECTIVO`, sin aplicar una migración a partir de suposiciones.

## Pruebas de reglas pendientes del enunciado

Estos casos se incorporarán a la aceptación cuando se acuerde e implemente cada regla. Los resultados esperados se concretarán con el criterio del centro.

| Regla | Casos que debe cubrir la prueba |
|---|---|
| Curso, saldo y nombramientos | Cambio de curso, agotamiento de un tipo de día, nombramiento parcial y sucesión de dos nombramientos dentro del mismo curso. |
| Plazos y excepciones | Un día antes y en el mínimo de siete días, límite de un mes según el calendario y registro de una excepción revisada. |
| Calendario y consecutividad | Primer y último día lectivo de cada ventana restringida, fiesta local aplicable y permiso en viernes con una segunda solicitud el lunes. |
| Capacidad y turnos | Salto de 20 a 21 docentes y de 200 a 201, reparto que da fracciones y prioridad de quien aún no ha disfrutado permisos. |
| Resolución, plan y trazabilidad | Denegación motivada, estado tras un plazo sin respuesta, registro de autor y fecha, comprobación del plan de actividades y derivación de una solicitud de dirección. |

## Registro de resultados

Para cada ejecución debe guardarse: ID de caso, fecha, entorno, pasos, datos ficticios usados, respuesta obtenida, evidencia, resultado y responsable. Los cambios necesarios sobre la base de pruebas deben documentarse, sin borrar datos de una instalación compartida.

La documentación anterior también anotaba incidencias locales de certificados Maven y cuentas con contraseñas desconocidas. No se han reproducido aquí; las variables de inicialización no sirven para restablecer contraseñas de cuentas existentes.
