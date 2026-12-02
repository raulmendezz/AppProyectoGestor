# Gestión digital de permisos por asuntos particulares

Proyecto intermodular de un equipo de tres estudiantes de 2.º DAM · Curso 2026/2027

Partimos de un trámite que se hacía en papel. Queríamos que un profesor pudiera pedir un día y consultar desde el móvil si seguía pendiente, y que dirección pudiera revisar esa misma solicitud desde el ordenador.

Lo primero que subimos a Git fue el prototipo en Flutter. Después conectamos el inicio de sesión, las solicitudes y el calendario a la API. Cuando añadimos WPF, ya podíamos trabajar sobre la misma solicitud desde dos aplicaciones. [Así fue avanzando el proyecto](05%20%E2%80%93%20planificacion.md#como-fue-avanzando-el-proyecto).

## Qué funciona hoy

| Tarea | Flutter | WPF |
|---|---|---|
| Iniciar sesión, ver el perfil y cambiar credenciales | Sí | Sí |
| Pedir un día, consultar solicitudes y anular una pendiente | Sí | Sí |
| Indicar el tipo de día y añadir un motivo | Envía la solicitud como lectiva | Permite elegir el tipo y escribir un motivo |
| Consultar el calendario y fichar | Sí | Sí |
| Resolver solicitudes y gestionar bloqueos | Consulta del calendario | Sí, con el perfil de administración |
| Consultar avisos y cambiar a modo oscuro | Sí | — |

Con Swagger también podemos importar profesorado desde XML y ajustar la capacidad diaria. [Desarrollo y contrato de la API](08%20%E2%80%93%20desarrollo.md).

## Por dónde empezar

- [Puesta en marcha](11%20%E2%80%93%20puesta_marcha.md) para arrancar la API y las aplicaciones.
- [Manual](12%20%E2%80%93%20manuales.md) para pedir un día, resolverlo y preparar la demostración.
- [Requisitos del enunciado](03%20%E2%80%93%20analisis-requisitos.md#cobertura-de-las-reglas-del-enunciado) para ver qué cubre esta versión.
- [Plan de pruebas](09%20%E2%80%93%20pruebas.md) para comprobar cada flujo con datos ficticios.
