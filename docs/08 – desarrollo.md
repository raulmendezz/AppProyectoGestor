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

## Aplicaciones

Flutter permite solicitar y consultar permisos y registrar la jornada. WPF se presenta como la herramienta de dirección para gestionar solicitudes y bloqueos. Ambos clientes utilizan la misma API REST.

## Contrato HTTP

Ejemplos de rutas del backend actual:

| Método y ruta | Función |
|---|---|
| `POST /api/auth/login` | Iniciar sesión. |
| `POST /api/moscosos-solicitudes` | Crear solicitud. |
| `PATCH /api/moscosos-solicitudes/{id}/estado` | Resolver solicitud. |
| `POST /api/fichajes/entrada` | Fichar. |
| `POST /api/fichajes/salida` | Desfichar. |

![Endpoints de credenciales y fichajes en Swagger](assets/swagger-fichajes.png)

## Fichaje y concurrencia

El servidor obtiene la hora y registra la entrada o salida del profesor autenticado. El servicio utiliza transacciones y bloquea el profesor durante la operación para evitar fichajes abiertos simultáneos. En esta entrega el registro de jornada se realiza desde Flutter. La concurrencia no se ha validado con una prueba específica.

