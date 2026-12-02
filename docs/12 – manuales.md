# Manual de usuario y administración

## Acceso común

1. Comprobar que la API y la base de datos están en marcha.
2. En **Configurar servidor** del login, indicar la URL de la API si difiere de la guardada.
3. Introducir el usuario y la contraseña vigentes y pulsar **Entrar**.
4. Consultar **Mi perfil** para ver la cuenta, el rol y los datos del profesor vinculado.

La cuenta ADMIN inicial no tiene profesor asociado. La sección para pedir permisos en Flutter se reserva a PROFESOR.

## Manual del profesorado

### Solicitar un día

**En Flutter:**

1. Abrir **Permisos → Pedir día**.
2. Elegir una fecha disponible.
3. Pulsar **Enviar solicitud**. El móvil la envía como lectiva y queda pendiente de resolución.

El formulario móvil no solicita motivo ni declaración de conformidad y no permite elegir el tipo de día.

**En WPF:**

1. Abrir **Permisos → Pedir día**.
2. Elegir fecha y tipo **Lectivo** o **No lectivo**.
3. Escribir, si se desea, un motivo de hasta 200 caracteres.
4. Marcar la declaración de conformidad.
5. Pulsar **Enviar solicitud**.

Los selectores limitan las fechas desde hoy hasta un año y excluyen fines de semana, bloqueos y días ya solicitados. La API puede rechazar la petición si los datos han cambiado desde que se cargó el calendario.

### Consultar o anular

En **Permisos** se muestran las solicitudes propias con su fecha, tipo y estado. WPF muestra además el motivo cuando existe. Para consultar cambios realizados por la dirección, actualizar la lista; en Flutter puede deslizarse hacia abajo.

La cruz de anulación está disponible para pendientes y pide confirmación. La anulación elimina el registro: no queda un estado ANULADA ni una copia en un historial de auditoría. El profesor no puede borrar solicitudes resueltas.

Una solicitud rechazada sigue ocupando la combinación profesor/fecha: el servidor no permite pedir de nuevo ese día mientras exista el registro.

### Calendario y avisos

El calendario permite cambiar de mes, plegar a semana, volver a hoy y consultar el día elegido. Los bloqueos se marcan en rojo y las solicitudes se distinguen por su estado.

Flutter ofrece **Avisos** con las solicitudes propias ya resueltas y los bloqueos actuales o próximos. Se actualizan al cargar la pantalla, con el botón de actualización o al deslizar. No son notificaciones push.

### Fichar y desfichar

1. Abrir **Inicio** y esperar la consulta de estado.
2. Pulsar **Fichar** para registrar una entrada.
3. Comprobar que aparece la entrada y el botón cambia a **Desfichar**.
4. Pulsar **Desfichar** para registrar la salida.

Puede registrarse la entrada en Flutter y la salida en WPF con la misma cuenta. Actualizar el estado en el segundo cliente antes de operar.

Las horas las asigna el servidor y se muestran en la zona local del dispositivo. El reloj de Inicio muestra la hora del equipo. Si la zona local del emulador es incorrecta, debe corregirse en sus ajustes de fecha y hora.

Cerrar sesión, cerrar la aplicación o cambiar de día no registra una salida. Si se pierde una respuesta, actualizar el fichaje antes de volver a intentarlo. No existe todavía una pantalla de historial de jornada.

## Credenciales y ajustes para ambos roles

En **Ajustes → Usuario y contraseña**:

1. Introducir la contraseña actual.
2. Cambiar el nombre, la contraseña o ambos.
3. Para conservar la contraseña, dejar vacíos los campos de nueva contraseña y confirmación.
4. Si se cambia, repetir la nueva contraseña y guardar.
5. Iniciar sesión de nuevo.

El nombre admite hasta 50 caracteres y debe estar libre. La contraseña nueva tiene un límite técnico de 72 bytes UTF-8; caracteres acentuados y otros símbolos pueden ocupar más de un byte.

Al guardar se cierra la sesión y los tokens antiguos dejan de ser válidos también en otros clientes. Cancelar no guarda cambios.

La URL se cambia en **Ajustes → Servidor** de Flutter o **Cambiar servidor** de WPF. Se conserva localmente y guardar una dirección diferente desde Ajustes cierra la sesión. Guardar la misma dirección no la cierra. Flutter permite además alternar el modo oscuro; esa preferencia se mantiene durante la ejecución, sin persistencia implementada.

## Manual de dirección: WPF

### Resolver solicitudes

1. Abrir **Permisos/Solicitudes** con una cuenta ADMIN.
2. Consultar **Pendientes**; filtrar por nombre del profesor y/o fecha si es necesario.
3. Revisar los datos y el motivo de la solicitud cuando exista.
4. Cambiar **Lectivo / No lectivo** si procede.
5. Pulsar **Aprobar** o **Rechazar** y confirmar.

La API comprueba que la solicitud siga pendiente y que haya capacidad al aprobar. La resolución no se puede deshacer desde esta pantalla ni repetirse mediante el endpoint de estado.

No existe un formulario para escribir el motivo de denegación. El texto mostrado como motivo pertenece a la solicitud del docente.

### Consultar resueltas y ocupación

**Resueltas** lista las aprobadas y rechazadas; se pueden aplicar los mismos filtros y actualizar los datos. No hay exportación de informes.

En **Calendario**, seleccionar una fecha para ver las solicitudes del día y el número de aprobadas frente a la capacidad diaria.

### Gestionar bloqueos

1. En **Calendario**, pulsar el control de creación de **Bloqueo**.
2. Indicar fecha inicial, final y tipo.
3. Guardar. El intervalo incluye los dos extremos.
4. Utilizar los controles del bloqueo para editarlo o borrarlo.

Un bloqueo nuevo impide crear o actualizar solicitudes dentro del intervalo. No cancela solicitudes existentes ni modifica sus estados; estas deben revisarse por separado.

Flutter no incluye controles para resolver solicitudes ni mantener bloqueos. Un ADMIN utiliza allí calendario, avisos de bloqueos, perfil y ajustes; el fichaje no está disponible para ese rol.

## Administración técnica mediante API

### Usar Swagger

1. Abrir `http://localhost:8080/swagger-ui.html`.
2. Ejecutar `POST /api/auth/login` con la cuenta ADMIN.
3. Copiar el campo `token` y utilizar **Authorize** del esquema Bearer.
4. Ejecutar el endpoint necesario y comprobar su respuesta.

Si la API se aloja en otro equipo, sustituir la dirección local por la URL correspondiente.

### Cambiar capacidad diaria

Ejecutar `PUT /api/configuracion/capacidad_diaria` con:

```json
{
  "clave": "capacidad_diaria",
  "valor": "6"
}
```

El valor debe ser un entero no negativo. Cero impide nuevas aprobaciones; no elimina las ya existentes. El cambio se aplica sin reinicio y es común a todos los profesores y tipos de día.

### Importar profesores

1. Preparar el XML con la estructura de `apiProyecto/ejemplos/profesores.xml` y datos ficticios para una demostración.
2. En Swagger, seleccionar `POST /api/profesores/importar-xml`.
3. Adjuntar el fichero en el campo **archivo** de multipart y ejecutar.
4. Comprobar la respuesta `201` con el número de importados.
5. Si hay un error, corregir el fichero antes de reenviarlo: una carga inválida no guarda profesores parcialmente.

El formato exige los diez campos del profesor, sin ID ni atributos XML. Los DNI no pueden repetirse en el archivo ni existir en la base. No se crean usuarios ni contraseñas. La importación de grupos y horarios y una pantalla de carga en clientes quedan pendientes.

El [ejemplo de XML](08%20%E2%80%93%20desarrollo.md#ejemplo-de-xml) sirve para preparar la primera carga.

### Cuentas y mantenimiento

Los CRUD de profesores, grupos y horarios están disponibles para ADMIN en la API. No hay endpoint de alta o restablecimiento de usuarios.

Las variables `ADMIN1_*` y `USER1_*` solo inicializan una base sin usuarios. No se deben borrar cuentas para intentar recuperar credenciales; esa recuperación requiere un procedimiento de administración todavía no implementado.

La guía para instalar y arrancar los módulos está en [Puesta en marcha](11%20%E2%80%93%20puesta_marcha.md).

## Guion para la demostración

Podemos repartir la demostración en tres partes, con una base de pruebas y cuentas ficticias.

1. **Flutter.** Entramos como profesor, pedimos un día y mostramos cómo queda pendiente. Después fichamos.
2. **WPF.** Entramos como administrador y resolvemos la solicitud. Actualizamos la lista de Flutter para ver el cambio. Luego entramos en WPF como profesor y cerramos el fichaje que quedó abierto desde el móvil.
3. **API y datos.** Importamos el XML desde Swagger. Repetimos la carga para mostrar el aviso de duplicado. Terminamos explicando [qué partes del enunciado cubrimos](03%20%E2%80%93%20analisis-requisitos.md#cobertura-de-las-reglas-del-enunciado) y qué queda pendiente.
