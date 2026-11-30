# Diseño de la solución

## Propuesta

Sistema cliente-servidor con una API REST central y dos clientes independientes. La API aplica la autorización, las reglas de negocio y la persistencia. Los clientes presentan los datos y realizan comprobaciones para facilitar la introducción de información.

Ambos clientes comparten identidad visual, autenticación, solicitudes propias, calendario, fichaje y ajustes de cuenta y conexión. WPF incorpora además las pantallas de gestión administrativa; Flutter incorpora avisos y modo oscuro.

## Flujo de una solicitud

```mermaid
sequenceDiagram
    actor P as Profesor
    participant C as Flutter o WPF
    participant A as API REST
    participant D as WPF de dirección
    P->>C: Elegir fecha y enviar
    C->>A: POST solicitud
    A->>A: Comprobar bloqueo y duplicado
    A-->>C: Solicitud PENDIENTE o error
    D->>A: Consultar solicitudes
    D->>A: PATCH estado APROBADA o RECHAZADA
    A->>A: Comprobar estado y capacidad al aprobar
    A-->>D: Estado guardado o error
    C->>A: Actualizar solicitudes
    A-->>C: Estado actual
```

Al crear, el servidor fuerza el estado pendiente. El profesor puede anular una pendiente; esta operación borra el registro. Una resolución no se puede repetir ni devolver a pendiente mediante el endpoint de cambio de estado.

El campo `motivo` describe la solicitud del profesor. No sustituye a la motivación de una denegación, que todavía no tiene campo ni flujo propio.

## Calendario y disponibilidad

El calendario permite navegar por meses o semanas, volver a hoy y seleccionar una fecha para consultar sus eventos. Los bloqueos incluyen fecha de inicio, fecha final y un tipo descriptivo.

- El profesor consulta bloqueos y solicitudes propias en ambos clientes.
- El administrador consulta los bloqueos en Flutter.
- En WPF, el administrador también ve las solicitudes del día, la ocupación aprobada frente a la capacidad y los controles para crear, editar y borrar bloqueos.
- Los formularios de solicitud excluyen fines de semana, días bloqueados y fechas ya solicitadas; limitan la selección desde hoy hasta un año.

El texto «Día libre» en Flutter indica que no se han cargado eventos para ese día. No representa por sí solo una autorización ni una comprobación de todos los requisitos del permiso.

## Flujo de fichaje

1. El profesor abre Inicio y el cliente consulta el fichaje actual.
2. Si no hay entrada abierta, **Fichar** envía una petición sin profesor ni hora en el cuerpo.
3. La API identifica al profesor mediante su cuenta y registra la hora del servidor.
4. **Desfichar** cierra ese mismo registro.
5. Ante un fallo de envío, el cliente exige actualizar el estado antes de volver a operar.

El reloj de Inicio usa la hora local del equipo o dispositivo. Las horas registradas las decide la API en UTC y los clientes las convierten a su zona local al mostrarlas.

## Interfaz

| Elemento | Diseño |
|---|---|
| Identidad | Azul `#1C3A70` y dorado `#E9BC3C` |
| Cabecera | Banda azul con borde inferior curvado |
| Contenido | Tarjetas y formularios con esquinas redondeadas |
| Estados | Pendiente en ámbar, aprobada en verde y rechazada en rojo |
| Navegación WPF | Inicio, Calendario, Permisos y Perfil; Ajustes desde Inicio |
| Navegación Flutter | Inicio, Calendario, Permisos, Avisos y Perfil; Permisos se oculta a ADMIN |
| Ajustes | Credenciales y servidor en ambos; apariencia también en Flutter |

Las vistas presentan estados de carga y errores según la operación. La gestión de WPF permite filtrar solicitudes por nombre del profesor y fecha, cambiar entre pendientes y resueltas y actualizar la lista.
