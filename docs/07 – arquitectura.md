# Arquitectura y tecnologías

## Arquitectura general

```mermaid
flowchart LR
    F["Flutter · Android / proyecto iOS"] -->|"HTTP y JSON · Bearer JWT"| A["API Spring Boot"]
    W["WPF · Windows"] -->|"HTTP y JSON · Bearer JWT"| A
    A --> S["Servicios y reglas de negocio"]
    S --> R["Repositorios JPA / consultas nativas"]
    R --> B[("MySQL / MariaDB")]
```

Los clientes solo acceden a la API. La identidad del usuario y los permisos se comprueban en el servidor; ocultar un botón en el cliente no sustituye a esa autorización.

La sesión de los clientes se mantiene en memoria. La URL del servidor se guarda localmente y puede cambiarse desde el login o Ajustes. Los datos de negocio se conservan en la base compartida.

## Tecnologías declaradas

| Tecnología | Declaración en el proyecto | Uso |
|---|---|---|
| Java | 17 en `pom.xml` | API |
| Spring Boot | 4.1.2 | Aplicación REST |
| Spring Security OAuth2 Resource Server | Dependencias de Spring Boot | JWT y autorización |
| Spring Data JPA, Hibernate y Lombok | Dependencias de Maven | Entidades y acceso a datos |
| MySQL Connector/J | Driver JDBC configurado | Conexión a MySQL; adaptación local utilizada también con MariaDB/XAMPP |
| Maven Wrapper | Distribución 3.9.9 | Preparación y ejecución de la API |
| Springdoc OpenAPI | 3.0.1 | Swagger UI y especificación OpenAPI |
| Flutter y Dart | Dart `^3.13.5` en `pubspec.yaml` | Cliente móvil |
| Provider, http, intl y shared_preferences | `pubspec.yaml` | Estado, peticiones, fechas y URL persistente |
| C# y WPF | `net9.0-windows` | Cliente de escritorio |
| MkDocs Material | Tema indicado en `mkdocs.yml` | Memoria técnica |

El destino de WPF es **.NET 9 para Windows**. Los README existentes recomiendan el SDK de .NET 10 para el entorno de desarrollo; eso no cambia el `TargetFramework` del proyecto ni elimina el requisito del runtime correspondiente al ejecutarlo.

El repositorio contiene proyectos Android e iOS para Flutter. La presencia del proyecto iOS no acredita una compilación o validación funcional de esa plataforma. No se incluyen proyectos Flutter web o Windows.

## Capas de la API

| Paquete | Responsabilidad |
|---|---|
| `controller` | Rutas REST, validación de entrada y códigos de respuesta |
| `service` | Reglas, propiedad de solicitudes y transacciones |
| `repository` | Interfaces JPA y consultas de horarios, solicitudes y fichajes |
| `model` | Ocho entidades y enumerados |
| `dto` | Contratos de autenticación, perfil, importación y fichaje; resumen de profesores |
| `exception` | Formato `ApiError` y traducción de excepciones a respuestas HTTP |
| `security` | Firma, validación y vigencia de JWT; reglas por rol |
| `config` | OpenAPI, cuentas iniciales y reloj UTC del servidor |

Las consultas de sesiones por día y el bloqueo de profesor para fichaje utilizan SQL nativo. El resto del acceso se apoya principalmente en Spring Data JPA.

## Organización de Flutter

| Carpeta dentro de `lib` | Responsabilidad |
|---|---|
| `config` | URL de la API, endpoints y tiempo de espera |
| `services` | Peticiones HTTP, token y traducción de errores |
| `providers` | Estado de autenticación, solicitudes, bloqueos, fichaje, calendario y tema |
| `models` | Modelos de usuario, profesor, solicitud, bloqueo y fichaje |
| `screens` | Pantallas de acceso, inicio, solicitudes, calendario, avisos, perfil y ajustes |
| `widgets` | Controles comunes, tarjetas y componentes de calendario y solicitudes |
| `navigation` | Cambio de sección y limpieza de sesión |
| `theme` y `utils` | Tema visual y utilidades de fechas |

`main.dart` carga la URL persistida, inicializa fechas en español y registra los proveedores globales.

## Organización de WPF

| Archivo o carpeta | Responsabilidad |
|---|---|
| `MainWindow.xaml.cs` | Navegación y respuesta a eventos de las vistas |
| `Views` | UserControls, tarjetas y ventanas de bloqueo, servidor y credenciales |
| `Services/ApiCliente.cs` | Cliente HTTP compartido con cabecera Bearer |
| `Data/Sesion.cs` | Usuario, token indirecto y listas en memoria |
| `Data/ConfiguracionLocal.cs` | Persistencia de la URL en `%LOCALAPPDATA%/AppEscritorioGestor/ajustes.json` |
| `Models` | Modelos y conversiones de JSON, fechas y enumerados |
| `App.xaml` | Colores, estilos y recursos visuales |

La lógica de interfaz utiliza código asociado a las vistas y eventos que recibe la ventana principal. No hay una capa de ViewModels que permita describirlo como una implementación MVVM.
