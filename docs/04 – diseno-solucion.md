# Diseño de la solución

## Propuesta

Dos aplicaciones con una misma identidad visual y una API compartida. En el diseño se utilizan tarjetas, navegación por secciones y colores para distinguir los estados.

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

## Flujo de una solicitud

Profesor solicita → API registra como pendiente → administrador revisa en WPF → API guarda la resolución → profesor consulta el estado actualizado.

## Flujo de fichaje

Profesor ficha → API guarda la entrada → el mismo profesor puede desfichar desde cualquiera de los dos clientes.
