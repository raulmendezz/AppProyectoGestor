# Diseño de la solución

## Propuesta

Dos aplicaciones con una misma identidad visual y una API compartida: Flutter para el profesorado y WPF orientada a dirección. En el diseño se utilizan tarjetas, navegación por secciones y colores para distinguir los estados.

| Estado | Color |
|---|---|
| Pendiente | Ámbar |
| Aprobada | Verde |
| Rechazada | Rojo |

## Interfaz

| Flutter: modo claro | Flutter: modo oscuro |
|:---:|:---:|
| ![Menú claro](assets/flutter-claro.png) | ![Menú oscuro](assets/flutter-oscuro.png) |

*Capturas del producto actual con una cuenta ficticia.*

## Escritorio: dirección

![Menú del administrador en WPF](assets/wpf-admin.png)

*Interfaz administrativa con acceso a solicitudes, calendario, perfil y ajustes.*

## Flujo de una solicitud

Profesor solicita → API registra como pendiente → administrador revisa en WPF → API guarda la resolución → profesor consulta el estado actualizado.

## Flujo de fichaje

Profesor ficha desde Flutter → API guarda la entrada → el profesor desficha desde el móvil → API registra la salida.
