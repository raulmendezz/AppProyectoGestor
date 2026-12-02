# Análisis de requisitos

## Requisitos funcionales y cobertura

La siguiente tabla describe funcionalidades presentes en el código, no una certificación de que todas sus pruebas hayan sido superadas.

| Funcionalidad | Disponibilidad |
|---|---|
| Acceso, perfil y cambio de credenciales | Flutter y WPF |
| Solicitar permisos, consultarlos y anular pendientes | Flutter y WPF |
| Motivo opcional y selección de tipo de día | WPF y API; Flutter envía lectivo |
| Aprobar o rechazar solicitudes; filtros | WPF y API, ADMIN |
| Calendario y bloqueos | Consulta en ambos; gestión en WPF y API |
| Fichar y desfichar | Flutter y WPF, PROFESOR |
| Avisos y tema oscuro | Flutter |
| Configurar URL del servidor | Flutter y WPF |
| Gestión de profesores, grupos y horarios; importación XML; capacidad diaria | API |

## Reglas de negocio implementadas

El servicio de solicitudes comprueba duplicados y fechas bloqueadas al crear o modificar; al aprobar comprueba el estado pendiente y la capacidad diaria. El fichaje comprueba que exista una única entrada abierta por profesor. La interfaz ayuda a seleccionar fechas válidas, pero no sustituye las comprobaciones del servidor.

## Cobertura de las reglas del enunciado

Todavía faltan reglas completas de saldo anual, plazos y días consecutivos, así como la motivación de denegaciones, el historial de cambios y la exportación de informes. La importación disponible es de profesores, no de grupos u horarios.

No se afirma que la aplicación cumpla todo el procedimiento administrativo. Las pruebas observadas se recogen en el [apartado de pruebas](09%20%E2%80%93%20pruebas.md).
