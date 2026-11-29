# app_proyecto

A new Flutter project.

## Getting Started

This project is a starting point for a Flutter application.

A few resources to get you started if this is your first Flutter project:

- [Learn Flutter](https://docs.flutter.dev/get-started/learn-flutter)
- [Write your first Flutter app](https://docs.flutter.dev/get-started/codelab)
- [Flutter learning resources](https://docs.flutter.dev/reference/learning-resources)

For help getting started with Flutter development, view the
[online documentation](https://docs.flutter.dev/), which offers tutorials,
samples, guidance on mobile development, and a full API reference.

## Revisión de presentación del Sprint 2

- Los logos de inicio de sesión y de la pantalla de carga utilizan el widget
  `ImagenConPlaceholder`: reserva su espacio mientras se carga la imagen y
  muestra un icono alternativo si no puede abrirse.
- El calendario diferencia carga, error, datos y día sin eventos. Si falla la
  consulta, muestra el mensaje y un botón **Reintentar**. Solo indica **Día libre**
  cuando las consultas necesarias han terminado correctamente.
- Inicio ajusta los textos y la altura de las tarjetas. Perfil y la pantalla de
  carga admiten desplazamiento cuando falta altura. El calendario permite
  desplazar el mes y los eventos y limita el ancho del panel en pantallas grandes.
  En vertical conserva el gesto de plegar; en horizontal el arrastre desplaza
  la página. El botón y el título permiten plegar en ambas orientaciones.
- Se mantienen las animaciones del logo, la transición al inicio de sesión,
  el plegado del calendario, la navegación y las funciones existentes.

### Comprobación automática

Desde esta carpeta, con las dependencias ya preparadas mediante `flutter pub get`:

```powershell
flutter test --no-pub
flutter analyze --no-pub
```

Las pruebas nuevas están en `test/sprint2_presentacion_test.dart` y
`test/imagenes_placeholder_test.dart`. Comprueban pantallas de 320 × 568,
1024 × 1366 y 800 × 400 píxeles lógicos; roles PROFESOR y ADMIN; formularios
con teclado; selector de fecha; imágenes pendientes, correctas y fallidas;
y carga, error, reintento y datos del calendario. Utilizan datos ficticios y
proveedores simulados, sin conectarse a la API ni a la base de datos.

Resultado de esta revisión: **92 pruebas correctas** (incluidas las existentes)
y `flutter analyze --no-pub` sin incidencias.

### Demostración en clase

1. Abrir Inicio, Calendario y Perfil y girar el emulador a horizontal.
2. Desplazar el calendario hasta las últimas filas del mes y plegarlo con su botón.
3. Abrir el formulario de solicitud y el selector de fecha.
4. Abrir el inicio de sesión y el cambio de credenciales y comprobar que se
   puede llegar a los botones con el teclado abierto.
5. Si la API no está disponible, abrir el calendario: debe mostrar el error y
   **Reintentar**, sin presentar el día como libre. Cuando la API vuelva a estar
   disponible, reintentar recupera las consultas.

Esta revisión modifica únicamente la presentación de Flutter y sus pruebas;
no cambia endpoints, reglas de negocio, tablas ni dependencias.
