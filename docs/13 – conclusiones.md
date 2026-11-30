# Conclusiones y mejoras futuras

## Resultados obtenidos

El código disponible reúne una API REST y dos clientes que comparten datos de permisos y fichajes.

- La API autentica mediante JWT y aplica permisos por rol y por propietario.
- El profesorado crea y consulta solicitudes y elimina las pendientes desde Flutter y WPF.
- WPF permite resolver solicitudes, filtrarlas por profesor y fecha y gestionar bloqueos del calendario.
- La API y WPF conservan el motivo opcional de la solicitud.
- Ambos clientes registran entradas y salidas mediante el mismo servicio y permiten cambiar credenciales y servidor.
- Flutter incorpora avisos, modo oscuro y estados de carga, error y ausencia de eventos en el calendario.
- La API incorpora CRUD de profesores, grupos y horarios, control de solapes e importación XML transaccional de profesores.
- La documentación principal describe la estructura actual y los pasos de preparación de cada módulo.

Estos resultados se refieren a la implementación revisada. La validación funcional de la versión actual debe completarse con los casos y evidencias del [plan de pruebas](09%20%E2%80%93%20pruebas.md).

## Limitaciones conocidas

| Área | Limitación |
|---|---|
| Procedimiento de permisos | No hay saldo por curso, cupos personales, antelación ni consecutividad completos |
| Resolución | No se guarda motivación de denegación, autor ni fecha de resolución |
| Trazabilidad | No hay historial de cambios; anular una pendiente elimina el registro |
| Diferencias entre clientes | Flutter no ofrece gestión administrativa de solicitudes/bloqueos ni campo de motivo |
| Usuarios | Sin alta, recuperación de contraseña o gestión de cuentas desde la API/interfaz |
| Importación | Solo profesores nuevos, con formato propio; no importa grupos ni horarios |
| Fichajes | Sin historial consultable, informes de jornada ni cierre automático |
| Concurrencia de permisos | Duplicados y capacidad se comprueban en servicios, sin las garantías transaccionales específicas del fichaje |
| Calendario | Un bloqueo no modifica solicitudes existentes y no se vuelve a validar al resolver |
| Base de datos | SQL inicial sin `configuracion`; actualización mediante JPA y sin migraciones versionadas |
| Calidad y despliegue | Sin batería automatizada de negocio ni evidencia actual de validación iOS o despliegue estable |

La configuración del servidor y Ajustes ya están implementados; los clientes no necesitan cambiar código para apuntar a otro equipo.

## Mejoras propuestas

1. **Validación del procedimiento.** Confirmar las reglas con el centro y modelar curso, presentación, saldos, cupos y requisitos pendientes.
2. **Resolución y trazabilidad.** Registrar motivación, autor y fecha de resolución y conservar anulaciones e historial.
3. **Coherencia de permisos.** Reforzar la concurrencia de duplicados y capacidad y definir el tratamiento de bloqueos añadidos después de solicitar.
4. **Cuentas y datos.** Incorporar administración de usuarios, recuperación de acceso e importación de grupos y horarios.
5. **Cobertura de clientes.** Completar motivo y gestión administrativa en Flutter según las necesidades acordadas.
6. **Pruebas e informes.** Automatizar casos de negocio y seguridad, validar ambos clientes y ofrecer historial y exportación.
7. **Operación.** Preparar migraciones, copias de seguridad, retención de datos y despliegue con transporte seguro.

## Aprendizajes y valoración

La API común permite compartir datos entre tecnologías distintas sin que los clientes accedan a la base. La autorización por propietario y el fichaje muestran por qué las reglas deben residir en el servidor, mientras que las validaciones de interfaz mejoran la experiencia de uso.

La revisión también muestra la necesidad de mantener separados el requisito deseado, la función implementada y la prueba ejecutada. Documentar esa diferencia permite planificar las siguientes entregas con una base verificable.
