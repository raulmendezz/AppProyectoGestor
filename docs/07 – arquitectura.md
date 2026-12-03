# Arquitectura y tecnologías

## Arquitectura general

![Arquitectura cliente-servidor](assets/arquitectura.svg)

En el alcance de esta entrega, Flutter es el cliente del profesorado y WPF el cliente de dirección. Los clientes envían peticiones HTTP a la API REST y reciben datos JSON. La API verifica la identidad y los permisos y accede a MySQL. Los clientes no se conectan directamente a la base de datos.

## Tecnologías utilizadas

| Tecnología | Uso |
|---|---|
| Flutter, Dart, Provider | Interfaz móvil y estado. |
| C#, WPF, XAML | Interfaz administrativa de escritorio. |
| Java, Spring Boot, Spring Security | API, lógica de negocio y autorización. |
| JPA, Hibernate, MySQL | Persistencia de datos. |
| Swagger / OpenAPI | Consulta y prueba de endpoints. |
| Figma | Prototipado visual. |
| Git, GitHub, Markdown, MkDocs | Versionado y documentación. |

## Capas de la API

`Controller` recibe la petición; `Service` aplica las reglas; `Repository` consulta o guarda los datos. Las entidades representan el modelo persistente.

Flutter separa pantallas, modelos, servicios y proveedores. WPF utiliza vistas XAML, código asociado a las vistas y un cliente HTTP común (`ApiCliente.cs`).

La demostración se realiza en Android y Windows; no acredita funcionamiento en iOS ni un despliegue de producción.
