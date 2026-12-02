# Desarrollo e implementación

## Estructura real

| Carpeta | Contenido |
|---|---|
| `AppMovilFlutter/` | Aplicación móvil. |
| `AppEscritorioWPF/` | Aplicación de escritorio. |
| `apiProyecto/` | API Java y archivos de base de datos. |
| `docs/` | Memoria Markdown. |

## Mapa de código por función

| Función | Clase o archivo de referencia |
|---|---|
| Estado en Flutter | `lib/providers/` |
| Comunicación WPF | `Services/ApiCliente.cs` |
| Solicitudes | `MoscosoSolicitudService.java` |
| Autenticación | `AuthService.java` |
| Fichaje | `FichajeService.java` |
| Importación de profesores | `ProfesorImportacionService.java` |

## Contrato HTTP

Ejemplos de rutas del backend actual:

| Método y ruta | Función |
|---|---|
| `POST /api/auth/login` | Iniciar sesión. |
| `POST /api/moscosos-solicitudes` | Crear solicitud. |
| `PATCH /api/moscosos-solicitudes/{id}/estado` | Resolver solicitud. |
| `POST /api/fichajes/entrada` | Fichar. |
| `POST /api/fichajes/salida` | Desfichar. |
| `POST /api/profesores/importar-xml` | Importar profesorado. |

![Endpoints de credenciales y fichajes en Swagger](assets/swagger-fichajes.png)

## Fichaje y concurrencia

El servidor obtiene la hora y registra la entrada o salida del profesor autenticado. El servicio utiliza transacciones y bloquea el profesor durante la operación para evitar fichajes abiertos simultáneos. La prueba cruzada entre clientes se documenta en el apartado de pruebas; la concurrencia no se ha validado con una prueba específica.

## Importación XML

La API recibe un fichero XML y valida los datos antes de guardar los profesores. `ProfesorImportacionService` utiliza una transacción para que la carga se realice completa o se rechace. El endpoint existe en Swagger; la ejecución completa con un archivo válido e inválido queda por documentar.
