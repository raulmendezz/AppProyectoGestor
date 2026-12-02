# Planificación y seguimiento

## Cómo fue avanzando el proyecto

Las fechas de este recorrido son las de los cambios que quedaron en Git.

### 18 de noviembre · El primer prototipo

Empezamos con Flutter. La primera versión ya tenía pantallas de acceso, inicio y calendario. Con esas pantallas podíamos recorrer la aplicación antes de conectar las solicitudes a la API.

### 23 y 24 de noviembre · Del ejemplo a la API

A medida que añadíamos pantallas, separamos los componentes del calendario y la navegación. Después conectamos el inicio de sesión y **Mis asuntos propios** a la API. El calendario dejó de mostrar eventos de ejemplo y empezó a cargar los bloqueos y las solicitudes del servidor.

### 25 a 28 de noviembre · El mismo permiso en el móvil y el ordenador

El 25 subimos la API, el cliente WPF y la primera versión de esta memoria en MkDocs. Al integrar las aplicaciones, el escritorio quedó como punto principal de trabajo para dirección. Un profesor puede enviar una solicitud en Flutter, dirección resolverla en WPF y el profesor verla actualizada al volver a cargar la lista. Así quedó el [flujo de una solicitud](04%20%E2%80%93%20diseno-solucion.md#flujo-de-una-solicitud).

### 29 y 30 de noviembre · Fichaje compartido y preparación de la entrega

Pasamos a guardar el fichaje en la API. Eso permite abrir la entrada en una aplicación y cerrarla en la otra. Añadimos el cambio de credenciales desde ambos clientes y la [importación de profesores desde XML](08%20%E2%80%93%20desarrollo.md#importacion-xml). El 30 revisamos la memoria con el código integrado y apuntamos qué pruebas faltaba ejecutar en esa versión.

## Calendario previsto en el enunciado

El enunciado propuso estos sprints. En el repositorio, por ejemplo, ya aparecen solicitudes conectadas a la API en noviembre, aunque el calendario las situaba en el sprint 5.

| Sprint | Fechas previstas | Trabajo previsto |
|---|---|---|
| 0 | 21/09/2026–04/10/2026 | Formación del equipo |
| 1 | 05/10/2026–18/10/2026 | Modelo E/R, tablero y primeras páginas de MkDocs |
| 2 | 19/10/2026–01/11/2026 | Bloqueos de calendario |
| 3 | 02/11/2026–15/11/2026 | Usuarios, sesiones y grupos |
| Revisión | 16/11/2026–22/11/2026 | Exposición del avance |
| 4 | 23/11/2026–06/12/2026 | Importación de profesorado desde XML |
| 5 | 07/12/2026–10/01/2027 | Registro de solicitudes |
| 6 | 11/01/2027–31/01/2027 | Informes para dirección y pruebas |
| 7 | 01/02/2027–21/02/2027 | Instalación, pruebas en el centro y manuales |
| Revisión final | 22/02/2027–28/02/2027 | Demostración y exposición final |

## Qué nos queda por cerrar

Lo primero es probar el recorrido completo con los dos perfiles y dejar constancia del resultado. Para completar el procedimiento del enunciado tenemos que concretar cómo se calculan los saldos y plazos, qué cuenta como día lectivo y cómo se guarda el motivo de una denegación. Los casos que podemos probar ahora y los que dependen de esas decisiones están en el [plan de pruebas](09%20%E2%80%93%20pruebas.md).
