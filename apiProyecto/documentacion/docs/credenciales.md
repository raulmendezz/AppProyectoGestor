# Usuario y contraseña

Flutter y WPF permiten cambiar las credenciales propias desde
**Ajustes → Usuario y contraseña**, tanto para ADMIN como para PROFESOR.

## Uso

1. Iniciar sesión y abrir el formulario de credenciales desde Ajustes.
2. Introducir la contraseña actual.
3. Cambiar el nombre de usuario, la contraseña o ambos. Para conservar la contraseña,
   dejar vacíos los campos de contraseña nueva y confirmación.
4. Si se cambia la contraseña, repetirla en la confirmación y guardar.
5. Iniciar sesión de nuevo con las credenciales actualizadas.

El formulario avisa si falta un dato, la confirmación no coincide o la API rechaza
el cambio. Cancelar conserva las credenciales anteriores.

## Comportamiento de la API

`PUT /api/auth/credenciales` exige la contraseña actual, valida que el nombre nuevo
esté libre y guarda los cambios juntos. La contraseña se almacena con BCrypt.
Se conserva el identificador del usuario, su rol y su profesor asociado.

Después de guardar, los tokens anteriores de esa cuenta dejan de permitir acceso,
también en el otro cliente. Las cuentas existentes no se recrean ni recuperan su
nombre inicial al reiniciar la API.

La estructura sigue siendo controlador → servicio → repositorio → base de datos.
Consultar el [contrato de los endpoints](api.md) para los campos y respuestas.
