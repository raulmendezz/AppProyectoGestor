# Caracterización del reto

## Contexto y problemática

El profesorado solicita permisos por asuntos particulares y la dirección decide sobre su concesión. Gestionar este proceso con formularios separados dificulta localizar solicitudes, conocer su estado y comprobar qué personas tienen un permiso aprobado para una fecha.

La aplicación pretende reducir la introducción repetida de datos y centralizar las comprobaciones. La decisión de aprobar o rechazar sigue correspondiendo a la dirección.

## Interesados

| Perfil | Necesidad | Respuesta actual |
|---|---|---|
| Profesorado | Pedir días y consultar su tramitación | Solicitudes propias, calendario y estado en móvil y escritorio |
| Dirección | Revisar peticiones y controlar la ocupación diaria | Gestión de solicitudes y bloqueos en WPF; endpoints de administración en la API |
| Administración del sistema | Preparar conexión, parámetros y datos | Variables de entorno, configuración dinámica e importación XML de profesores |
| Alumnado y familias | Continuidad de la actividad educativa | Beneficiarios indirectos; sin acceso propio a la aplicación |

En el código existen dos roles: `ADMIN` y `PROFESOR`. Dirección y administración del sistema comparten el rol `ADMIN`; no son roles técnicos separados.

## Alcance implementado

- Autenticación con JWT, consulta del perfil y cambio de credenciales propias.
- Solicitudes de un día, con tipo lectivo o no lectivo y estado pendiente, aprobado o rechazado.
- Motivo opcional de la solicitud en la API y WPF.
- Calendario con bloqueos por intervalo y consulta de solicitudes propias.
- Resolución administrativa, filtros por profesor y fecha y ocupación diaria en WPF.
- Capacidad diaria ajustable desde la API, sin reinicio.
- CRUD de profesores, grupos y horarios e importación XML de profesores en la API.
- Fichaje y desfichaje del profesor en ambos clientes.
- Configuración persistente de la URL de la API; avisos y modo oscuro en Flutter.

Las pantallas de Flutter y WPF tienen una identidad visual común, pero su cobertura funcional es diferente. La tabla de [Inicio](index.md) resume esa diferencia.

## Alcance pendiente

- Cálculo de días asignados, disponibles y disfrutados por curso y tipo de día.
- Reglas de antelación, consecutividad, cupos personales y nombramientos sucesivos.
- Fecha de presentación, curso, responsable y motivación de la resolución.
- Historial de cambios y anulaciones conservado como auditoría.
- Registro y comprobación del plan de actividades para el alumnado.
- Tratamiento específico de las solicitudes de directores y directoras.
- Importación de grupos y horarios, informes y exportación de datos.
- Interfaces de administración de usuarios y de gestión completa en Flutter.

Los turnos figuraban en los requisitos iniciales, pero no tienen entidad, campo ni regla en el modelo actual. Su eventual incorporación requiere confirmar primero la necesidad con el centro.
