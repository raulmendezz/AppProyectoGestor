# Despliegue y puesta en marcha

## Requisitos

| Componente | Requisito según los archivos del proyecto |
|---|---|
| Base de datos | MySQL; el entorno local también contempla MariaDB desde XAMPP |
| API | JDK 17 y Maven Wrapper incluido |
| WPF | Windows y SDK de .NET 10 para el proyecto `net10.0-windows` |
| Flutter | SDK de Flutter cuyo Dart satisfaga `^3.13.5`; emulador o dispositivo con herramientas Android |
| iOS | Proyecto incluido; requiere entorno macOS/Xcode y validación específica pendiente |
| Documentación | Python, MkDocs y Material para MkDocs |

Cada bloque de comandos de esta página parte de una terminal en la **carpeta raíz del proyecto**, salvo cuando se indica que continúa en la misma terminal.

## 1. Preparar la base de datos

1. Iniciar MySQL o el servicio correspondiente de XAMPP.
2. Para una instalación nueva, importar `apiProyecto/database/gestion_digital_permisos.sql` con una herramienta como phpMyAdmin.
3. Revisar la conexión en `apiProyecto/src/main/resources/application.properties`.
4. Si la base ya existe, conservarla y revisar su esquema antes de realizar cambios; no es necesario volver a importar todo el SQL para cada arranque.

La URL de reserva incluye `createDatabaseIfNotExist=true`; permite intentar crear la base si el usuario tiene permisos. `spring.jpa.hibernate.ddl-auto=update` intenta crear o actualizar las tablas del modelo. La tabla `configuracion`, ausente del script SQL, se incorpora por esta vía.

No se incluye una herramienta de migraciones versionadas. El SQL no transforma tablas existentes. Si hay valores o restricciones con `NO LECTIVO`, seguir primero la revisión descrita en `apiProyecto/database/revision_tipo_lectivo.txt`. El valor actual de la aplicación es `NO_LECTIVO`.

## 2. Configurar la API

| Variable | Obligatoria | Valor de reserva o función |
|---|---|---|
| `DB_URL` | No | JDBC MySQL en localhost:3306, base `gestion_digital_permisos` |
| `DB_USERNAME` | No | `root` |
| `DB_PASSWORD` | No | Vacía |
| `JWT_SECRET` | Sí | Clave HS256: preparar al menos 32 bytes aleatorios |
| `JWT_EXPIRACION_MINUTOS` | No | `60` |
| `ADMIN1_USERNAME` | No | `admin` |
| `ADMIN1_PASSWORD` | Sí | Contraseña inicial del administrador |
| `USER1_USERNAME` | No | `user` |
| `USER1_PASSWORD` | Sí | Contraseña inicial de la cuenta de profesor |

Las tres variables obligatorias deben estar disponibles para el proceso Java. Si el equipo ya está preparado, conservar sus valores.

En Windows pueden definirse como variables de usuario desde **Editar las variables de entorno de esta cuenta**. Después hay que volver a abrir VS Code y las terminales para que hereden los nuevos valores.

Para generar un valor aleatorio para `JWT_SECRET`, ejecutar localmente y guardar el resultado en esa variable:

```powershell
$bytesJwt = New-Object byte[] 32
$generadorJwt = [Security.Cryptography.RandomNumberGenerator]::Create()
$generadorJwt.GetBytes($bytesJwt)
$generadorJwt.Dispose()
[Convert]::ToBase64String($bytesJwt)
```

Las contraseñas y la clave generada se conservan en el entorno local; no se añaden a esta memoria. El proyecto no incluye un cargador de archivos `.env`: crear ese archivo por sí solo no proporciona las variables al proceso Java.

## 3. Arrancar la API

Desde PowerShell:

```powershell
cd apiProyecto
.\mvnw.cmd spring-boot:run
```

En un sistema con shell compatible:

```bash
cd apiProyecto
./mvnw spring-boot:run
```

También puede abrirse `apiProyecto/src/main/java/com/example/api_bloqueoDias/ApiBloqueoDiasApplication.java` en VS Code y ejecutar con **F5**, con el soporte de Java instalado y las mismas variables disponibles.

`java -version` permite comprobar el JDK activo en la terminal. Si hay varias versiones instaladas, comprobar también el JDK que utiliza el editor.

Esperar al arranque completo. Por defecto:

- API: `http://localhost:8080`.
- Swagger UI: `http://localhost:8080/swagger-ui.html`.
- OpenAPI: `http://localhost:8080/v3/api-docs`.

### Inicialización

Si `usuarios` está vacía, `DataSeeder` crea las cuentas iniciales y vincula el profesor de ejemplo. Si hay usuarios, conserva sus nombres y contraseñas. Cambiar las variables iniciales no recupera una contraseña olvidada ni crea una cuenta que falte en una base ya poblada.

`ConfiguracionService` crea `capacidad_diaria = "5"` cuando no existe esa clave.

## 4. Ejecutar WPF

```powershell
cd AppEscritorioWPF
dotnet run --project AppEscritorioGestor.csproj
```

También puede abrirse `AppEscritorioWPF/AppEscritorioGestor.slnx` con un IDE compatible.

En el login, abrir **Configurar servidor** y usar `http://localhost:8080` si la API está en ese equipo. La dirección se guarda en `%LOCALAPPDATA%/AppEscritorioGestor/ajustes.json`.

Si aparece un error de framework al ejecutar, comprobar:

```powershell
dotnet --list-sdks
dotnet --list-runtimes
```

La aplicación requiere el runtime de escritorio correspondiente a `net10.0-windows`.

## 5. Ejecutar Flutter

```powershell
cd AppMovilFlutter
flutter pub get
flutter devices
flutter run
```

Seleccionar un dispositivo compatible o utilizar el selector de VS Code.

| Dónde se ejecuta el cliente | Dirección para la API del ordenador |
|---|---|
| WPF en el mismo ordenador | `http://localhost:8080` |
| Emulador Android estándar | `http://10.0.2.2:8080` |
| Móvil físico en la misma red | `http://<IP-del-ordenador>:8080`, accesible desde el móvil |
| Android por USB con redirección ADB | `http://localhost:8080`, tras configurar `adb reverse tcp:8080 tcp:8080` |

El valor inicial de Flutter es `http://10.0.2.2:8080`. Puede cambiarse desde **Configurar servidor** en el login o desde **Ajustes → Servidor**. La URL guardada tiene prioridad sobre el valor de compilación `API_URL`.

Sin URL persistida también puede indicarse al ejecutar, desde una terminal en la raíz:

```powershell
cd AppMovilFlutter
flutter run --dart-define=API_URL=http://10.0.2.2:8080
```

En un móvil físico, `localhost` identifica al propio móvil salvo que se utilice la redirección ADB. Para conexión por red, revisar acceso al puerto 8080 y el cortafuegos del ordenador.

## 6. Comprobación inicial

1. Abrir Swagger UI para confirmar que la API responde.
2. Iniciar sesión con las cuentas vigentes.
3. Consultar el perfil y el calendario.
4. Con PROFESOR, crear una solicitud de prueba y comprobarla en WPF con ADMIN.
5. Registrar una entrada, actualizar el otro cliente y registrar la salida.
6. Ejecutar los casos necesarios del [plan de pruebas](09%20%E2%80%93%20pruebas.md) y guardar sus resultados.

## 7. Generar la documentación

En la raíz, con Python disponible:

```powershell
py -m pip install mkdocs-material
py -m mkdocs serve
```

El sitio de desarrollo se sirve por defecto en `http://127.0.0.1:8000`. En la misma carpeta, para validar y generar el sitio estático:

```powershell
py -m mkdocs build --strict
```

La salida predeterminada es `site/`. Si el lanzador `py` no encuentra la instalación en Windows, usar la ruta del intérprete instalado. Por ejemplo, en PowerShell se puede ejecutar `& "<ruta a python.exe>" -m mkdocs build --strict`. En otros sistemas, sustituir `py` por el comando de Python instalado.

## 8. Publicar la memoria en GitHub Pages

1. Revisar [publicación y privacidad](10%20%E2%80%93%20seguridad.md#publicacion-y-privacidad) y comprobar las páginas generadas.
2. Desde la raíz, ejecutar el comando. MkDocs genera la memoria y sube el resultado a la rama `gh-pages` de `origin`.

```powershell
py -m mkdocs gh-deploy --strict
```

3. En **Settings → Pages**, seleccionar **Deploy from a branch**, rama `gh-pages` y carpeta `/ (root)`. Abrir la URL publicada y comprobar el inicio, la búsqueda y al menos un enlace a otro apartado.

GitHub Pages sirve el HTML generado desde `docs/`. La API, la base de datos y los dos clientes se ejecutan según los pasos anteriores. En un repositorio público, el código y su historial de Git son consultables independientemente del sitio de Pages.

[Publicación en MkDocs](https://www.mkdocs.org/user-guide/deploying-your-docs/#project-pages) · [Configuración de GitHub Pages](https://docs.github.com/en/pages/getting-started-with-github-pages/configuring-a-publishing-source-for-your-github-pages-site)

## Diagnóstico

| Síntoma | Revisar |
|---|---|
| La API falla por una propiedad no resuelta | Variables obligatorias heredadas por Java/VS Code |
| Error de conexión a la base | Servicio iniciado, URL, permisos y credenciales `DB_*` |
| El cliente no conecta | URL accesible desde ese dispositivo, API en marcha y cortafuegos |
| Login falla después de cambiar credenciales | Usar los datos nuevos; las variables iniciales no restablecen cuentas |
| Token rechazado | Volver a iniciar sesión por caducidad o cambio de credenciales |
| Error al leer el tipo de día | Esquema y valores antiguos; revisar `NO_LECTIVO` |
| Fichaje incierto tras perder conexión | Actualizar el estado antes de volver a enviar |
| Error al descargar dependencias Maven | Red y certificados del entorno Java/Maven; conservar la validación TLS |

El despliegue estable en un servidor del centro y las pruebas con profesorado voluntario siguen pendientes de documentar.
