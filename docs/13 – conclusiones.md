# Conclusiones y mejoras futuras

Hemos construido un prototipo que conecta dos aplicaciones a una API y una base de datos compartidas. Las pruebas realizadas muestran los estados de permisos, los bloqueos del calendario y el registro de un fichaje iniciado en WPF y cerrado en Flutter.

## Problemas y soluciones técnicas

| Necesidad técnica | Solución aplicada |
|---|---|
| Compartir datos entre aplicaciones | API REST y MySQL. |
| Conectar escritorio y emulador a la API | URL configurable en los clientes. |
| Distinguir profesor y administrador | Autenticación y autorización en el servidor. |
| Compartir una entrada y su salida | Registro centralizado de fichajes. |

Estas son decisiones de diseño comprobables; no representan una lista de incidencias históricas fechadas.

## Qué nos queda por mejorar

- Completar las reglas administrativas pendientes, especialmente saldos y plazos.
- Ampliar las pruebas de errores, seguridad y concurrencia.
- Incorporar historial de cambios, motivación de resoluciones e informes.
- Validar el producto con el centro antes de su implantación.

El objetivo de esta entrega es mostrar el avance real del proyecto, no presentarlo como un sistema terminado.
