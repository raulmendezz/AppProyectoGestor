# Desarrollo e implementación

## Estructura real

```text
AppProyectoGestor/
├── apiProyecto/
│   ├── src/main/java/com/example/api_bloqueoDias/
│   ├── src/main/resources/application.properties
│   ├── database/
│   ├── documentacion/
│   ├── ejemplos/profesores.xml
│   ├── pom.xml
│   └── mvnw.cmd
├── AppMovilFlutter/
│   ├── lib/
│   ├── assets/
│   ├── android/
│   ├── ios/
│   └── pubspec.yaml
├── AppEscritorioWPF/
│   ├── Data/
│   ├── Models/
│   ├── Services/
│   ├── Views/
│   ├── AppEscritorioGestor.csproj
│   └── AppEscritorioGestor.slnx
├── docs/
├── mkdocs.yml
└── README.md
```

Las carpetas `target`, `bin`, `obj`, `build` y `.dart_tool` contienen resultados o archivos generados; no son la fuente del comportamiento descrito.

## Mapa de código por función

Las clases Java están en `apiProyecto/src/main/java/com/example/api_bloqueoDias/`, los archivos Dart en `AppMovilFlutter/lib/` y las vistas XAML en `AppEscritorioWPF/Views/`. Los códigos RF salen de la [lista de requisitos](03%20%E2%80%93%20analisis-requisitos.md#relacion-entre-requisitos-y-pruebas).

| Función | API y persistencia | Clientes y guía |
|---|---|---|
| Acceso y credenciales · RF01–RF02 | `AuthController`, `AuthService`, `JwtTokenService`, tabla `usuarios` | `login_screen.dart`, `credenciales_screen.dart`, `LoginView.xaml` y `CredencialesFormWindow.xaml`. [Ajustes y credenciales](12%20%E2%80%93%20manuales.md#credenciales-y-ajustes-para-ambos-roles) |
| Solicitudes y resolución · RF03–RF05, RF07 | `MoscosoSolicitudController`, `MoscosoSolicitudService`, `ConfiguracionService` | `solicitudes_screen.dart`, `SolicitudPermisoView.xaml`, `SolicitudesView.xaml` y `GestionSolicitudesView.xaml`. [Flujo de una solicitud](04%20%E2%80%93%20diseno-solucion.md#flujo-de-una-solicitud) |
| Calendario y avisos · RF06, RF12 | `BloqueoCalendarioController` y `MoscosoSolicitudService` | `calendario_screen.dart`, `avisos_screen.dart`, `CalendarioView.xaml` y `BloqueoFormWindow.xaml`. [Calendario y avisos](12%20%E2%80%93%20manuales.md#calendario-y-avisos) |
| Datos del centro e importación · RF08–RF09 | `ProfesorController`, `GrupoAlumnadoController`, `SesionHorarioController`, `ConsultasController` y `ProfesorImportacionService` | Operaciones desde Swagger. [Modelo de datos](06%20%E2%80%93%20modelo_datos.md) · [Importación XML](#importacion-xml) |
| Fichajes · RF10 | `FichajeController`, `FichajeService`, tabla `fichajes` | `fichajes_service.dart`, `fichajes_provider.dart` y `HomeView.xaml`. [Fichar y desfichar](12%20%E2%80%93%20manuales.md#fichar-y-desfichar) |
| Servidor · RF11 | `application.properties` configura la conexión a la base; cada cliente elige la URL de la API | `api_config.dart`, `configuracion_servidor_dialog.dart`, `ServidorFormWindow.xaml` y `AppEscritorioWPF/Data/ConfiguracionLocal.cs`. [Puesta en marcha](11%20%E2%80%93%20puesta_marcha.md) |

## Contrato HTTP

La API utiliza JSON, fechas `yyyy-MM-dd` y cabecera `Authorization: Bearer <token>`. La carga XML utiliza multipart. Swagger UI se publica por defecto en `/swagger-ui.html` y la especificación en `/v3/api-docs`.

| Recurso | Operaciones | Acceso |
|---|---|---|
| `/api/auth/login` | POST | Público |
| `/api/auth/me` | GET | Autenticado |
| `/api/auth/credenciales` | PUT | Cambiar credenciales propias |
| `/api/bloqueos-calendario` | GET colección/ID, POST, PUT ID, DELETE ID | Lectura autenticada; escritura ADMIN |
| `/api/configuracion` | GET colección/clave, PUT clave | Lectura autenticada; escritura ADMIN |
| `/api/profesores` | GET colección/ID, POST, PUT ID, DELETE ID | ADMIN |
| `/api/profesores/importar-xml` | POST multipart, campo `archivo` | ADMIN |
| `/api/grupos-alumnado` | GET colección/código, POST, PUT código, DELETE código | ADMIN |
| `/api/sesiones-horario` | GET colección/ID, POST, PUT ID, DELETE ID | ADMIN |
| `/api/consultas/sesiones-por-dia` | GET | ADMIN |
| `/api/moscosos-solicitudes` | GET colección/ID, POST, PUT ID, DELETE ID | ADMIN o propietario; PROFESOR solo modifica/elimina pendientes |
| `/api/moscosos-solicitudes/{id}/estado` | PATCH | ADMIN |
| `/api/fichajes/actual` | GET | PROFESOR, estado propio |
| `/api/fichajes/entrada` | POST sin cuerpo | PROFESOR |
| `/api/fichajes/salida` | POST sin cuerpo | PROFESOR |

No existe un CRUD público de usuarios ni un endpoint de historial de fichajes. La consulta de sesiones devuelve el día de la semana y su número de sesiones, sin constituir un sistema completo de informes.

### Acceso y perfil

`POST /api/auth/login` requiere `username` y `password`. Devuelve `200` con `token`, `tipo` (Bearer), `expiraEnSegundos`, `username` y `rol`. `GET /api/auth/me` devuelve `username`, `rol` y `profesor`, que puede ser `null`.

### Crear una solicitud

Ejemplo para una cuenta PROFESOR, usando una fecha de prueba disponible:

```json
{
  "fecha": "2026-12-10",
  "estado": "PENDIENTE",
  "tipoLectivo": "LECTIVO",
  "motivo": "Ejemplo ficticio"
}
```

La validación de entrada exige fecha, estado y tipo lectivo. Después, el servicio fuerza PENDIENTE y obtiene el profesor de la cuenta autenticada. Para ADMIN debe indicarse también `profesor: { "idProfesor": ... }`. El identificador de solicitud lo genera la base de datos.

La creación correcta responde `201` con la solicitud guardada. Resolver utiliza `PATCH /api/moscosos-solicitudes/{id}/estado` con `{ "estado": "APROBADA" }` o `RECHAZADA`.

### Actualizar una solicitud

`PUT /api/moscosos-solicitudes/{id}` valida la misma entidad de entrada: deben enviarse `fecha`, `estado` y `tipoLectivo`, aunque solo se quiera cambiar el motivo o el tipo. Un cuerpo que incluya únicamente el campo modificado no cumple ese contrato.

El servicio copia fecha, tipo, motivo si no es nulo y, para ADMIN, el profesor si se proporciona. **No copia el estado recibido**: la resolución se realiza exclusivamente mediante PATCH. El profesor solo puede actualizar sus pendientes; ADMIN puede modificar los datos de solicitudes resueltas, conservando su estado.

Omitir `motivo` o enviarlo como `null` conserva el valor; enviarlo como cadena vacía lo borra. Esta distinción permite que WPF cambie el tipo sin eliminar el texto ya guardado.

### Identificadores y respuestas de perfil

Los endpoints de profesores responden con `ProfesorResumenDto`: `id`, `nombre`, `apellidos`, `departamento` y `especialidad`. En cambio, el profesor de `/api/auth/me` utiliza `idProfesor` e incluye también el teléfono. La solicitud serializada contiene `idSolicitud` y un objeto `profesor` con `idProfesor`. Los clientes deben respetar el nombre de cada campo según su endpoint.

### Errores

`ApiError` contiene `timestamp`, `status`, `error`, `message` y `path`.

| Código | Significado |
|---|---|
| 400 | Datos inválidos, JSON incorrecto o XML no válido |
| 401 | Token ausente/no válido o credenciales incorrectas |
| 403 | Rol o propietario sin permiso |
| 404 | Recurso no encontrado |
| 409 | Conflicto con una regla o con la integridad de los datos |
| 413 | Archivo de importación demasiado grande |
| 415 | Tipo de contenido no admitido |
| 500 | Fallo interno; el detalle se registra en el servidor |

## Funciones de los clientes

**Flutter.** Provider organiza el estado de sesión, listas y fichaje. Los servicios comparten las cabeceras, el tiempo límite de 10 segundos y la lectura de errores. La solicitud móvil se envía como lectiva y no incluye motivo; el administrador puede cambiar el tipo desde WPF. El calendario es de consulta y la pantalla Avisos combina solicitudes resueltas propias y bloqueos actuales o futuros.

**WPF.** Las vistas avisan a `MainWindow` mediante eventos. `ApiCliente` concentra las peticiones y `Sesion` mantiene los datos cargados. Incluye formulario con motivo opcional y tipo de día, gestión administrativa con filtros y calendario con mantenimiento de bloqueos y ocupación.

Cambiar de servidor desde Ajustes cierra la sesión en ambos clientes. La URL persistida en Flutter tiene prioridad sobre `--dart-define=API_URL`; en WPF se carga desde el archivo de configuración local.

## Credenciales y vigencia del token

`PUT /api/auth/credenciales` recibe `passwordActual` y, opcionalmente, `nuevoUsername` y `nuevaPassword`. Comprueba la contraseña actual, la disponibilidad del nombre y el límite de 72 bytes UTF-8 de BCrypt. Una actualización correcta devuelve `204`.

La actualización se guarda en una transacción. Genera un nuevo hash y obliga a iniciar sesión de nuevo. Los JWT incluyen un sello HMAC vinculado a la cuenta, su rol y su hash actual; el servidor comprueba la vigencia en cada petición. Un cambio invalida también los tokens utilizados desde el otro cliente.

## Fichaje y concurrencia

`FichajeService` usa un `Clock` UTC del servidor. El profesor se obtiene del usuario autenticado; los clientes no envían identificador ni horas.

`GET /api/fichajes/actual` devuelve `200` con `fichado` y `fichaje` (nulo si no hay una entrada abierta). `POST /api/fichajes/entrada` devuelve `201` y `POST /api/fichajes/salida` devuelve `200`, ambos con `idFichaje`, `entrada` y `salida`. Las fechas se devuelven en UTC y `salida` es nula hasta cerrar el fichaje.

Entrada y salida se ejecutan con aislamiento `READ_COMMITTED`, bloqueando la fila del profesor mediante `SELECT ... FOR UPDATE`. Así se serializan las operaciones de ese profesor y se evita abrir dos intervalos mediante peticiones simultáneas del servicio.

Los clientes consultan el estado al mostrar Inicio y al recuperar actividad. Tras un error de envío exigen una nueva consulta, porque la respuesta puede perderse después de guardarse la operación.

La aprobación de permisos usa un recuento seguido de guardado, sin un bloqueo equivalente al del fichaje. La garantía de capacidad ante aprobaciones simultáneas requiere validación y refuerzo.

## Importación XML

Añadimos la importación para poder dar de alta a varios profesores de una vez. Se hace desde Swagger con `POST /api/profesores/importar-xml`. El fichero va en el campo `archivo` y el límite por defecto es de 1 MB.

Primero se valida el archivo entero. Si hay un campo inválido o un DNI duplicado, se rechaza la carga completa. Si todo es correcto, responde `201` con el número de altas en `importados`. Importar una ficha solo da de alta al profesor. Su cuenta de acceso es independiente.

### Ejemplo de XML

`apiProyecto/ejemplos/profesores.xml` contiene un archivo de prueba. Cada alta se escribe como un bloque `<profesor>` dentro de `<profesores>`.

```xml
<profesores>
  <profesor>
    <nombre>Profesor Uno</nombre>
    <apellidos>Ejemplo Ficticio</apellidos>
    <dni>FICTICIO-XML-01</dni>
    <cp>00000</cp>
    <localidad>Localidad de prueba</localidad>
    <telefono>000000000</telefono>
    <direccion>Dirección ficticia 1</direccion>
    <cuerpo>Profesorado de prueba</cuerpo>
    <especialidad>Informática</especialidad>
    <departamento>Tecnología</departamento>
  </profesor>
</profesores>
```

Los diez campos son obligatorios. El servidor genera el ID y rechaza etiquetas desconocidas o repetidas, atributos y DTD. Los [pasos de carga](12%20%E2%80%93%20manuales.md#importar-profesores) y los [casos de prueba P28–P31](09%20%E2%80%93%20pruebas.md#casos-de-aceptacion-y-regresion) recogen las respuestas que se pueden comprobar con este ejemplo.

## Documentación y control de versiones

El `mkdocs.yml` de la raíz genera esta memoria desde `docs/`. También hay notas técnicas de la API en `apiProyecto/documentacion/`. La [puesta en marcha](11%20%E2%80%93%20puesta_marcha.md) recoge los comandos para trabajar con la versión actual y [Planificación](05%20%E2%80%93%20planificacion.md) cuenta cómo llegamos hasta ella.
