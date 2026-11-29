# AppProyectoGestor

Proyecto de gestión de permisos con API Spring Boot, aplicación móvil Flutter y cliente de escritorio WPF.

## Estructura

- `apiProyecto`: API Spring Boot y script de base de datos.
- `AppMovilFlutter`: aplicación móvil.
- `AppEscritorioWPF`: aplicación de escritorio para Windows.
- `docs`: documentación del proyecto.
- `pruebas`: comprobaciones adicionales del proyecto.

## Requisitos

- MySQL o MariaDB, por ejemplo desde XAMPP.
- Java compatible con el proyecto, configurado en VS Code para ejecutar la API.
- SDK de Flutter y un emulador o dispositivo para el cliente móvil.
- Windows y el **SDK de .NET 10** para compilar y ejecutar WPF desde la terminal.

## Preparación y arranque

Abrir la carpeta principal del proyecto en VS Code. Cada bloque de comandos de esta guía parte de una terminal situada en esa carpeta principal.

### 1. Base de datos y API

1. Iniciar MySQL desde XAMPP.
2. Para una instalación nueva, importar `apiProyecto/database/gestion_digital_permisos.sql`, por ejemplo desde phpMyAdmin. Si la base ya está preparada, continuar utilizándola: no hace falta importar el script en cada ejecución.
3. Revisar la configuración de conexión de `apiProyecto/src/main/resources/application.properties`. Los valores predeterminados apuntan a `gestion_digital_permisos` en el mismo equipo; `DB_URL`, `DB_USERNAME` y `DB_PASSWORD` permiten adaptarlos.
4. La configuración actual también requiere que el proceso Java tenga definidas las variables de entorno `JWT_SECRET`, `ADMIN1_PASSWORD` y `USER1_PASSWORD`. Sus valores se configuran localmente; si ya están preparados en el equipo, se conserva esa configuración. `JWT_SECRET` es la clave de firma de los tokens y las otras dos variables establecen las contraseñas iniciales de ejemplo. Las cuentas iniciales solo se crean cuando no hay usuarios; no se restablecen sus contraseñas en cada arranque.
5. Abrir `apiProyecto/src/main/java/com/example/api_bloqueoDias/ApiBloqueoDiasApplication.java` y pulsar **F5** con el soporte de Java de VS Code instalado. Esperar a que termine el arranque antes de iniciar sesión desde los clientes.

Swagger queda disponible en `http://localhost:8080/swagger-ui.html`.

Más información en [el README de la API](apiProyecto/README.md).

#### Configurar la API en un ordenador nuevo (una sola vez)

Este paso prepara las tres variables que ya exige la API. Si el equipo ya arranca
correctamente con su configuración, se conservan sus valores actuales.

1. En Windows, buscar **Editar las variables de entorno de esta cuenta**.
2. En **Variables de usuario**, crear las siguientes entradas con **Nueva**:

   | Nombre | Valor que debe preparar cada usuario |
   |---|---|
   | `JWT_SECRET` | Una clave aleatoria para firmar los tokens; puede generarse con los comandos siguientes. |
   | `ADMIN1_PASSWORD` | La contraseña inicial elegida para la cuenta de ejemplo `admin`. |
   | `USER1_PASSWORD` | La contraseña inicial elegida para la cuenta de ejemplo `user`. |

3. Para generar una clave aleatoria, abrir PowerShell y ejecutar:

   ```powershell
   $bytesJwt = New-Object byte[] 32
   $generadorJwt = [Security.Cryptography.RandomNumberGenerator]::Create()
   $generadorJwt.GetBytes($bytesJwt)
   $generadorJwt.Dispose()
   [Convert]::ToBase64String($bytesJwt)
   ```

   Copiar el valor mostrado en la variable de usuario `JWT_SECRET`. Se guarda
   localmente, junto con las otras dos variables; sus valores no se añaden al
   README ni a archivos que vayan a subirse a GitHub.

4. Guardar los cambios, cerrar las ventanas de VS Code y las terminales anteriores
   y volver a abrir VS Code para que reciba la configuración nueva.
5. Con MySQL iniciado y la base preparada, abrir el `main` de la API y pulsar **F5**.

Si la base no tiene usuarios, la API crea las cuentas de ejemplo `admin` y `user`
con las contraseñas indicadas. Si ya tiene usuarios, conserva sus cuentas y sus
contraseñas actuales: estas variables no restablecen las contraseñas al arrancar.
Después de esta preparación inicial se sigue el arranque habitual con F5.

La explicación de los ámbitos de las variables está en la
[documentación de Microsoft](https://learn.microsoft.com/en-us/powershell/module/microsoft.powershell.core/about/about_environment_variables).

### 2. Preparación de Flutter

Con el SDK de Flutter instalado, ejecutar:

```powershell
cd AppMovilFlutter
flutter pub get
```

Esto prepara las dependencias después de descargar o clonar el proyecto. A continuación, seleccionar el emulador o dispositivo y ejecutar la aplicación desde VS Code, o usar `flutter run` en esa misma terminal.

La dirección de la API puede cambiarse desde **Configurar servidor**. Para el emulador Android estándar, la dirección del servidor del ordenador es `http://10.0.2.2:8080`; en un dispositivo físico hay que configurar una dirección accesible desde ese dispositivo.

### 3. Ejecutar WPF desde VS Code o PowerShell

Con Windows, el SDK de .NET 10 instalado y la API y MySQL en marcha, abrir una terminal en la carpeta principal y ejecutar:

```powershell
cd AppEscritorioWPF
dotnet run --project AppEscritorioGestor.csproj
```

El comando prepara las dependencias necesarias, compila y abre la aplicación. Puede utilizarse desde la terminal integrada de VS Code o desde PowerShell; para este procedimiento no es necesario abrir Visual Studio.

En **Configurar servidor**, usar `http://localhost:8080` si la API se ejecuta en el mismo ordenador. Iniciar sesión con las credenciales vigentes de la base de datos, incluidas las contraseñas nuevas si se han cambiado desde otro cliente.

También se puede abrir `AppEscritorioWPF/AppEscritorioGestor.slnx` en Visual Studio y ejecutar el proyecto.

Más información en [el README de WPF](AppEscritorioWPF/README.md).

## Archivos que se regeneran

Flutter, Java y WPF generan carpetas como `.dart_tool`, `build`, `target`, `bin` y `obj` al preparar las dependencias, compilar y ejecutar. Los `.gitignore` del proyecto las excluyen de Git. Se conservan el código fuente, las pruebas y los archivos que declaran las dependencias, incluido `pubspec.lock`.

Referencias: [comandos de Flutter](https://docs.flutter.dev/reference/flutter-cli) y [ejecución con dotnet run](https://learn.microsoft.com/en-us/dotnet/core/tools/dotnet-run).
