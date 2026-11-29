# Aplicación móvil Flutter

Cliente móvil del proyecto de gestión de permisos. Se conecta a la misma API que
la aplicación de escritorio WPF.

## Preparación y ejecución

Con el SDK de Flutter instalado, abrir una terminal en esta carpeta y ejecutar:

```powershell
flutter pub get
flutter run
```

También se puede seleccionar el emulador o dispositivo y ejecutar desde VS Code.
La API y MySQL deben estar en marcha para iniciar sesión y utilizar los servicios.

La dirección se puede cambiar desde **Configurar servidor**. Para el emulador Android
estándar y una API en el ordenador anfitrión, usar `http://10.0.2.2:8080`.

Consultar la [preparación general](../README.md) para la base de datos y la API.

## Funciones

- Solicitudes de permisos, calendario, avisos y perfil según el rol del usuario.
- Reloj y fichaje del profesor, compartido con WPF mediante la API.
- Cambio de usuario y contraseña desde Ajustes.
- Calendario con estados de carga, error, reintento y día sin eventos.
- Logos con imagen alternativa si falla la carga y pantallas con desplazamiento
  cuando falta espacio.

Las horas de fichaje las asigna la API; la aplicación las muestra en la zona local
del dispositivo. El administrador puede consultar el reloj, sin botón de fichaje.
