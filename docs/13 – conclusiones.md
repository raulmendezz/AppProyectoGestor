# Conclusiones y mejoras futuras

Hemos desarrollado un prototipo que conecta dos aplicaciones a una API y una base de datos compartidas. Las pruebas muestran la gestión de permisos desde el móvil, su resolución desde dirección, los bloqueos del calendario y el registro de jornada del profesorado.

## Problemas y soluciones técnicas

| Necesidad técnica | Solución aplicada |
|---|---|
| Compartir datos entre aplicaciones | API REST y MySQL. |
| Distinguir profesor y administrador | Autenticación y autorización por rol en el servidor. |
| Registrar la jornada del profesor | Registro centralizado de entradas y salidas. |

## Qué nos queda por mejorar

- Completar las reglas administrativas pendientes, especialmente saldos y plazos.
- Ampliar las pruebas de errores y seguridad.
- Incorporar historial de cambios, motivación de resoluciones e informes.
- Validar el producto con el centro antes de su implantación.

El objetivo de esta entrega es mostrar el avance real del proyecto, no presentarlo como un sistema terminado.
