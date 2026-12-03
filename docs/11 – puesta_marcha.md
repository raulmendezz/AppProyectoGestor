# Puesta en marcha

## Requisitos

MySQL o el servicio local compatible, JDK 17 según el proyecto Maven, SDK de .NET 10 en Windows y Flutter con las dependencias del proyecto. Para la documentación: Python y MkDocs Material.

## 1. Base de datos y API

Iniciar MySQL. Para una instalación nueva, revisar el SQL de `apiProyecto/database/` y configurar la conexión de `application.properties`. Hibernate actualiza el esquema, incluida la tabla `configuracion`. No volver a importar el SQL sobre una base existente sin comprobarla.

Configurar localmente `DB_URL`, `DB_USERNAME` y `DB_PASSWORD` según el entorno. Proporcionar `JWT_SECRET`, `ADMIN1_PASSWORD` y `USER1_PASSWORD` al proceso Java. No publicar estos valores.

Desde la raíz, en PowerShell:

```powershell
cd apiProyecto
.\mvnw.cmd spring-boot:run
```

Swagger: `http://localhost:8080/swagger-ui.html`.

## 2. Aplicaciones

En terminales independientes, desde la raíz:

```powershell
cd AppEscritorioWPF
dotnet run --project AppEscritorioGestor.csproj
```

```powershell
cd AppMovilFlutter
flutter pub get
flutter run
```

| Cliente | URL local de la API |
|---|---|
| WPF | `http://localhost:8080` |
| Emulador Android | `http://10.0.2.2:8080` |

Las direcciones corresponden al entorno local de desarrollo. La configuración de conexión forma parte de la puesta en marcha técnica.

## 3. Documentación

Desde la raíz:

```powershell
python -m mkdocs serve
python -m mkdocs build
```

Para publicar desde un repositorio Git con permisos de escritura:

```powershell
python -m mkdocs gh-deploy
```

GitHub Pages sirve la rama `gh-pages` desde `/ (root)`. Este procedimiento publica la memoria, no la API ni las aplicaciones.

[Documentación publicada](https://raulmendezz.github.io/AppProyectoGestor/)
