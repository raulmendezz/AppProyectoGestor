# Pruebas y validación

## Qué hemos comprobado

Pruebas manuales realizadas el **2 de diciembre de 2026** en local con datos ficticios. Los resultados siguientes se limitan a las operaciones observadas y a las capturas disponibles.

| Prueba | Resultado observado |
|---|---|
| Acceso a los menús | Se muestran las interfaces de profesor y administrador. |
| Apariencia | El menú de Flutter se muestra en tema claro y oscuro. |
| Solicitudes | Una pendiente, una aprobada y una rechazada aparecen en WPF. |
| Calendario | Flutter muestra esos estados y el bloqueo de exámenes. |
| Fichaje cruzado | Entrada desde WPF y salida desde Flutter; ambas almacenadas en MySQL. |
| API y base de datos | Swagger accesible y ocho tablas visibles en phpMyAdmin. |

## Evidencias de solicitudes y calendario

![Solicitud pendiente en WPF](assets/wpf-pendientes.png)

*Solicitud del 21 de diciembre pendiente; opciones de resolución y filtros disponibles.*

![Solicitudes resueltas en WPF](assets/wpf-resueltas.png)

*Solicitud del 4 de diciembre aprobada y del 10 rechazada.*

![Calendario de Flutter](assets/flutter-calendario.png)

*Los tres estados y el bloqueo del 14 al 18 de diciembre aparecen en el calendario del profesor.*

## Prueba de integración: fichaje multiplataforma

Se registró la entrada desde WPF con el profesor de prueba y la salida desde Flutter, utilizando la misma cuenta y API.

![Fichaje abierto en WPF](assets/wpf-fichaje.png)

![Entrada y salida almacenadas en MySQL](assets/mysql-fichaje.png)

| Resultado en la base de datos | Valor |
|---|---|
| ID de fichaje | 1 |
| ID de profesor | 1 |
| Entrada | 02/12/2026 21:04:05 |
| Salida | 02/12/2026 21:08:41 |
| Duración | 4 min 36 s |

**Resultado:** las dos marcas temporales se guardaron en el mismo registro. Las horas indicadas son las que aparecen en la base de datos, no las del reloj visible del dispositivo.

## Pruebas pendientes

Falta documentar la ejecución de pruebas de credenciales incorrectas, acceso a recursos ajenos, rechazo de duplicados y fechas bloqueadas, capacidad diaria, fichajes simultáneos e importaciones XML válidas e inválidas. También falta realizar una validación con usuarios del centro.

No se presenta una batería automatizada de negocio ni una validación exhaustiva del sistema.
