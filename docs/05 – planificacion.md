# Planificación y seguimiento

## Metodología propuesta

La planificación original plantea trabajo por sprints y seguimiento en GitHub Projects, con objetivos y criterios de aceptación para cada incremento.

El equipo confirma que las fechas de sprints son una propuesta provisional y que el desarrollo real no coincidió exactamente con ellas. Esta copia permite revisar entregables de código, pero no contiene el historial de Git ni una exportación del tablero para reconstruir las fechas reales.

## Calendario original

| Sprint | Inicio previsto | Fin previsto | Título previsto |
|---|---|---|---|
| 0 | 21/09/2026 | 04/10/2026 | Formación de equipos |
| 1 | 05/10/2026 | 18/10/2026 | Modelo E/R, GitHub Projects, MkDocs inicio |
| 2 | 19/10/2026 | 01/11/2026 | Bloqueo calendario |
| 3 | 02/11/2026 | 15/11/2026 | Perfiles de usuarios, sesiones, grupos |
| Revisión | 16/11/2026 | 22/11/2026 | Exposición |
| 4 | 23/11/2026 | 06/12/2026 | Importar XML: profesor |
| 5 | 07/12/2026 | 10/01/2027 | Registro de solicitudes |
| 6 | 11/01/2027 | 31/01/2027 | Informes finales y pruebas finales |
| 7 | 01/02/2027 | 21/02/2027 | Implementación y manuales |
| Revisión final | 22/02/2027 | 28/02/2027 | Exposición |

## Seguimiento del código a 30/11/2026

| Entregable | Evidencia disponible | Trabajo pendiente |
|---|---|---|
| Calendario y bloqueos | API y mantenimiento desde WPF; consulta desde Flutter | Validar escenarios con solicitudes existentes |
| Usuarios, roles y sesiones | JWT, perfil, autorización por propietario y cambio de credenciales | Gestión de altas y recuperación de cuentas |
| Profesores, grupos y horarios | Entidades, CRUD y control de solapes | Pantallas administrativas e importación de grupos/horarios |
| Importación de profesores | Endpoint XML, validación transaccional y archivo ficticio | Contrastar el formato con un archivo real del centro |
| Solicitudes | Creación, consulta, anulación, motivo en WPF y resolución administrativa | Saldo, plazos completos, motivación y auditoría |
| Fichajes | Registro compartido entre Flutter y WPF | Historial e informes de jornada |
| Clientes | Navegación, perfil y configuración de servidor; avisos y tema en Flutter | Completar funciones administrativas en móvil |
| Documentación | Memoria organizada en 14 páginas de MkDocs | Incorporar evidencias de pruebas y validación del centro |

La disponibilidad de solicitudes y fichajes en el código no se usa para inventar fechas de entrega ni para marcar automáticamente sprints futuros como completados.

## Reparto de tareas

El equipo confirmado está formado por Marcel, Raúl y Samuel. Los archivos disponibles no permiten asignar con fiabilidad la autoría de cada módulo. El reparto individual, las horas dedicadas y las fechas reales deben completarse con el registro del equipo.

## Siguientes pasos

1. Ejecutar y registrar el plan de pruebas con ambos roles y clientes.
2. Confirmar con el centro las reglas y los datos pendientes del procedimiento.
3. Priorizar saldo y cupos, motivación de resoluciones y trazabilidad.
4. Completar importaciones, informes e interfaces pendientes.
5. Validar instalación y uso con profesorado voluntario.
