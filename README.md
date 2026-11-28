# AppProyectoGestor

Proyecto de gestión de permisos con API Spring Boot, aplicación móvil Flutter y cliente de escritorio WPF.

## Estructura

- `apiProyecto`: API Spring Boot.
- `AppMovilFlutter`: aplicación móvil.
- `AppEscritorioWPF`: aplicación de escritorio.
- `docs`: documentación del proyecto.

## Preparación de Flutter

Es necesario tener instalado el SDK de Flutter.

Después de descargar o clonar el proyecto, abre una terminal en la carpeta principal y ejecuta:

```powershell
cd AppMovilFlutter
flutter pub get
```

Este comando obtiene las dependencias y genera la configuración local de paquetes. Espera a que termine antes de ejecutar la aplicación.

Para comprobar el análisis del código:

```powershell
flutter analyze --no-pub
```

Para utilizar las funciones conectadas al servidor, la API debe estar arrancada y conectada a MySQL.
