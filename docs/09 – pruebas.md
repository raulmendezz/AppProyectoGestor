# Pruebas y validación

## Qué hemos comprobado

Pruebas manuales en local con datos ficticios durante la preparación de la entrega. Los resultados se limitan a las operaciones observadas.

| Prueba | Resultado observado |
|---|---|
| Acceso y apariencia | Menú del profesor en Flutter (claro y oscuro) y menú de dirección en WPF. |
| Gestión de solicitudes | Creación y anulación en Flutter; aprobación y rechazo desde WPF. |
| Calendario | Flutter muestra los estados y el bloqueo de exámenes. |
| Integración | Las resoluciones de dirección aparecen al consultar los permisos desde Flutter. |
| Registro de jornada | Entrada registrada desde Flutter; se muestra la opción de desfichar. |
| API y base de datos | Swagger accesible y ocho tablas visibles en phpMyAdmin. |

## Evidencias de solicitudes y calendario

![Solicitud pendiente en WPF](assets/wpf-pendientes.png)

*Solicitud del 21 de diciembre pendiente; opciones de resolución y filtros disponibles.*

![Solicitudes resueltas en WPF](assets/wpf-resueltas.png)

*Solicitud del 4 de diciembre aprobada y del 10 rechazada.*

![Calendario de Flutter](assets/flutter-calendario.png)

*Los tres estados y el bloqueo del 14 al 18 de diciembre aparecen en el calendario del profesor.*

## Registro de jornada

![Entrada registrada desde Flutter](assets/flutter-fichaje.png)

*Fotograma de la demostración real del 2 de diciembre. Se observa la confirmación de entrada y el botón Desfichar.*

## Pruebas pendientes

Ampliar las comprobaciones de credenciales incorrectas, acceso a recursos ajenos, duplicados, fechas bloqueadas, capacidad diaria y concurrencia. Falta validar el producto con usuarios del centro. No se afirma que todas las reglas estén verificadas.
