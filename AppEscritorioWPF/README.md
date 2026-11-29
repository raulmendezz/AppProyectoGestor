# Cliente de escritorio WPF

Utiliza la misma API que Flutter, con la dirección configurada desde el login o Ajustes.

## Ejecutar desde VS Code o PowerShell

Requisitos: Windows, el **SDK de .NET 10** instalado y la API y MySQL en marcha.
Desde una terminal abierta en la carpeta principal del proyecto:

```powershell
cd AppEscritorioWPF
dotnet run --project AppEscritorioGestor.csproj
```

El comando prepara las dependencias, compila y abre WPF. Funciona desde la terminal
integrada de VS Code o desde PowerShell, sin necesidad de abrir Visual Studio.
Si la terminal ya está en `AppEscritorioWPF`, ejecutar solo el segundo comando.

En **Configurar servidor**, usar `http://localhost:8080` si la API está en el mismo
ordenador. Entrar con las credenciales vigentes, incluidas las contraseñas nuevas
si se han cambiado desde Flutter o WPF.

Como alternativa, abrir `AppEscritorioGestor.slnx` en Visual Studio y ejecutar el proyecto.

Consultar también la [preparación general del proyecto](../README.md) y la
[referencia de dotnet run](https://learn.microsoft.com/en-us/dotnet/core/tools/dotnet-run).

## Fichaje y desfichaje

Inicio conserva el saludo y las tarjetas existentes. Añade un reloj con la hora local
del equipo y, para el profesor conectado, su estado de fichaje.

- **Fichar** registra una entrada y pasa a **Desfichar** cuando lo confirma la API.
- **Desfichar** cierra esa misma entrada y vuelve a **Fichar**.
- Se consulta el estado al entrar en Inicio, al volver a activar la ventana y al
  pulsar el botón de actualizar.
- El administrador ve el reloj, sin botón de fichaje.
- Cerrar sesión o cerrar WPF no registra una salida automática.
- Si falla un envío, hay que actualizar el estado antes de volver a intentarlo:
  la API podría haber guardado el cambio aunque se perdiera la respuesta.

La API identifica al profesor mediante su token y asigna las horas. WPF utiliza los
endpoints `/api/fichajes/actual`, `/api/fichajes/entrada` y `/api/fichajes/salida` y la
tabla `fichajes` ya creada para Flutter. No guarda un registro separado en el equipo.
Las horas UTC de la API se muestran en la zona local de Windows.

## Cambiar usuario y contraseña

Desde **Ajustes → Usuario y contraseña**, tanto ADMIN como PROFESOR pueden cambiar
sus propias credenciales. Se exige la contraseña actual y se confirma la nueva
contraseña si se cambia. Dejarla vacía conserva la que ya tenía la cuenta.

El formulario comprueba el nombre, la confirmación y el límite UTF-8 de BCrypt. La
API sigue siendo quien valida la contraseña actual y los nombres ocupados. WPF no
guarda contraseñas en los ajustes locales.

Al guardar se cierra la sesión, se limpian los datos en memoria y se vuelve al login.
Hay que entrar con las nuevas credenciales. Los tokens anteriores de esa cuenta
dejan de servir también en otros clientes conectados.

Mientras se guarda se bloquean el doble envío y el cierre del formulario. Un error
mantiene la sesión y permite corregir los datos; cancelar no guarda cambios.

## Archivos principales

| Archivo | Función |
|---|---|
| `Services/ApiCliente.cs` | Llamadas autenticadas a los endpoints existentes |
| `Models/Fichaje.cs` | Identificador y horas de entrada y salida recibidos de la API |
| `Views/HomeView.xaml` y `.xaml.cs` | Reloj, consulta del estado y botones de fichaje |
| `Views/AjustesView.xaml` y `.xaml.cs` | Acceso al formulario de credenciales |
| `Views/CredencialesFormWindow.xaml` y `.xaml.cs` | Formulario, validaciones y resultado del cambio |
| `MainWindow.xaml.cs` | Limpieza de sesión y navegación al login tras guardar |

Las pantallas mantienen el estilo de recursos de `App.xaml` y la organización con
eventos que ya usaba el equipo. No se añaden dependencias ni cambios a la API o SQL.

## Comprobaciones aisladas

Desde la carpeta principal del repositorio, en Windows con el SDK .NET 10:

```powershell
dotnet run --project pruebas/wpf/PruebasWpf.csproj
```

Es un ejecutable de comprobaciones sin bibliotecas adicionales. Carga los controles
y estilos reales, usa únicamente un servidor simulado en un puerto local aleatorio
y coloca las preferencias de ese proceso en una carpeta temporal. No muestra
ventanas ni utiliza la API, XAMPP o los ajustes habituales del usuario.

Comprueba contratos HTTP, roles, entrada y salida, estado recuperado, doble pulsación,
errores, respuestas pendientes de vistas anteriores, validaciones, cambio de
credenciales y navegación al login. Genera capturas de los controles en su carpeta
temporal para revisar la presentación.

## Prueba manual con datos ficticios

1. En una instalación de pruebas, iniciar sesión como profesor en WPF.
2. Fichar desde Inicio y comprobar que cambia a **Desfichar**.
3. Entrar con el mismo profesor en Flutter y actualizar el fichaje: debe aparecer
   también **Desfichar**.
4. Registrar la salida desde uno de los dos clientes y actualizar el otro. Deben
   mostrar el mismo estado y conservar un solo intervalo en la BD.
5. En WPF, cambiar las credenciales desde Ajustes. Comprobar el retorno al login y
   entrar con los datos nuevos.
6. Repetir con un nombre ocupado o contraseña actual incorrecta: debe mostrar el
   error sin cerrar la sesión.
7. Entrar como administrador: debe tener el reloj y acceso al cambio de credenciales,
   sin poder fichar.

Referencias técnicas: [temporizador de WPF](https://learn.microsoft.com/en-us/dotnet/api/system.windows.threading.dispatchertimer?view=windowsdesktop-10.0)
y [control del cierre de una ventana](https://learn.microsoft.com/en-us/dotnet/api/system.windows.window.closing?view=windowsdesktop-10.0).
