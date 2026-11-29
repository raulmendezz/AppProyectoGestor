# Demostración del cambio de credenciales (tarea #6)

## Qué se puede explicar al profesor

«El usuario introduce su contraseña actual para confirmar que es él. La API comprueba
que el nombre nuevo esté libre y guarda los cambios juntos. La contraseña se guarda
con BCrypt. Se conserva el mismo usuario, su rol y su profesor. Después tiene que
iniciar sesión otra vez, y los tokens antiguos ya no permiten acceder.»

La estructura sigue siendo controlador → servicio → repositorio → base de datos.
La seguridad comprueba también que las credenciales del token sigan vigentes.
No se modifica el esquema ni se cambia el funcionamiento de las solicitudes o del motivo.

## Prueba manual con una cuenta de ejemplo

Hacerla en una instalación de pruebas, con datos ficticios.

1. Iniciar sesión en Flutter y abrir **Ajustes → Usuario y contraseña**.
2. Escribir un usuario distinto, por ejemplo `docente_demo`, y una contraseña actual
   incorrecta. Debe aparecer un error sin modificar la cuenta.
3. Repetir con la contraseña actual correcta y dejar vacía la contraseña nueva.
   Debe volver al login. Entrar con `docente_demo` y la contraseña de antes.
4. Comprobar que el perfil y las solicitudes siguen perteneciendo al mismo profesor.
5. Cambiar solo la contraseña, repetirla en la confirmación y guardar. Entrar con la
   nueva contraseña; la anterior debe fallar.
6. Intentar usar el nombre de otra cuenta de prueba. Debe rechazarse sin guardar cambios.
7. En el siguiente arranque de la API de pruebas, comprobar que las cuentas renombradas
   conservan sus datos y no se recrean con el nombre original.

WPF incorpora también el formulario en **Ajustes → Usuario y contraseña**. Utiliza
el mismo endpoint, exige la contraseña actual y vuelve al login al guardar. Si un
cliente estaba conectado cuando se cambiaron las credenciales desde el otro, debe
volver a iniciar sesión. La guía del escritorio está en `AppEscritorioWPF/README.md`.

## Pruebas automáticas aisladas

Desde `apiProyecto`, con Java 25 en esta terminal:

```powershell
.\mvnw.cmd "-Dmaven.compiler.proc=full" test
```

`src/test/resources/application.properties` configura una base H2 en memoria.
`CambioCredencialesTest` comprueba datos válidos e inválidos, permisos, conservación
del profesor y rol, contraseñas BCrypt, revocación de tokens, caducidad y el inicializador.
Las cuentas de prueba no cambian la base MySQL utilizada por el equipo.

Desde `AppMovilFlutter`:

```powershell
flutter test --no-pub
flutter analyze --no-pub
```

`credenciales_test.dart` comprueba el formulario y el contrato HTTP con respuestas
simuladas, sin conectarse a una API real. Las pruebas existentes también deben pasar.

## Referencias técnicas

- [Validación adicional de JWT en Spring Security](https://docs.spring.io/spring-security/reference/servlet/oauth2/resource-server/jwt.html).
- [Límite de BCrypt y pruebas UTF-8 de Spring Security](https://github.com/spring-projects/spring-security/blob/main/crypto/src/test/java/org/springframework/security/crypto/bcrypt/BCryptPasswordEncoderTests.java).
