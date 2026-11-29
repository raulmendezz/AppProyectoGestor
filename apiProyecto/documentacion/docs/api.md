# Endpoints de la API

Las solicitudes admiten el campo opcional `motivo` (hasta 200 caracteres). Se guarda al crear
la solicitud y se devuelve en las consultas. Si un `PUT` omite el campo o envía `null`,
se conserva el motivo anterior; una cadena vacía permite borrarlo. Los clientes que no
utilizan este campo siguen funcionando con los mismos endpoints y datos obligatorios.
Con la configuración actual `spring.jpa.hibernate.ddl-auto=update`, la columna nullable
se añade al reiniciar la API; las solicitudes existentes quedan con motivo nulo.

Base URL: `http://localhost:8080`

> **Seguridad (Sprint 3):** todos los endpoints requieren JWT excepto `POST /api/auth/login`. Envía el token como `Authorization: Bearer <token>`.

## Roles

| Rol | Permisos |
|---|---|
| `ADMIN` | Lectura y escritura en los recursos de gestión, resolver solicitudes y cambiar sus propias credenciales. El fichaje es exclusivo de profesores. |
| `PROFESOR` | Lectura (GET) de bloqueos y configuración (profesores, grupos y sesiones: 403; su perfil lo obtiene con `/api/auth/me`). En solicitudes solo ve, crea, edita y borra **las suyas**. Puede cambiar sus credenciales y registrar sus propios fichajes. |

Un `PROFESOR` recibe `403 Forbidden` en:

- Cualquier petición a `/api/profesores`, `/api/grupos-alumnado`, `/api/sesiones-horario` y `/api/consultas` (también GET).
- POST/PUT/DELETE de `/api/bloqueos-calendario`, `/api/profesores`, `/api/grupos-alumnado` y `/api/sesiones-horario`.
- PUT de `/api/configuracion/{clave}`.
- PATCH `/api/moscosos-solicitudes/{id}/estado`.
- GET/PUT/DELETE de una solicitud de otro profesor.
- Si es suya pero ya no está `PENDIENTE`: PUT/DELETE → `409 Conflict`.

Las solicitudes de un `PROFESOR` se asocian al profesor enlazado a su usuario (campo `id_profesor` de `usuarios`). Si no tiene ninguno → `409 Conflict`.

---

## Autenticación `/api/auth`

| Método | Ruta | Descripción | Auth |
|---|---|---|---|
| POST | `/api/auth/login` | Obtiene un token JWT | Público |
| GET | `/api/auth/me` | Usuario logueado y su profesor | Cualquier rol |
| PUT | `/api/auth/credenciales` | Cambia las credenciales propias | Cualquier rol |

### POST /api/auth/login — body
```json
{ "username": "admin", "password": "miPassword" }
```

### POST /api/auth/login — respuesta 200
```json
{
  "token": "eyJhbGc...",
  "tipo": "Bearer",
  "expiraEnSegundos": 3600,
  "username": "admin",
  "rol": "ADMIN"
}
```

Credenciales incorrectas → `401 Unauthorized` con formato `ApiError`.

### PUT /api/auth/credenciales — body

```json
{
  "passwordActual": "clave_actual_ficticia",
  "nuevoUsername": "docente_prueba",
  "nuevaPassword": "clave_nueva_ficticia"
}
```

La contraseña actual es obligatoria. Se puede omitir `nuevoUsername` o `nuevaPassword`
para conservar ese dato; `null` también lo conserva. Debe existir algún cambio.
El usuario se obtiene del token, nunca de un identificador enviado en el cuerpo.
No se permite cambiar el rol ni el profesor asociado.

- Nombre de usuario: entre 1 y 50 caracteres; se quitan los espacios de los extremos.
- Contraseña nueva: no vacía ni formada solo por espacios, con un máximo técnico de
  72 bytes UTF-8 por BCrypt. Los espacios de la contraseña se conservan.
- `204 No Content`: cambio guardado. Hay que iniciar sesión con las credenciales nuevas.
- `400 Bad Request`: faltan datos, no hay cambios o los valores no son válidos.
- `401 Unauthorized`: falta el token, ya no es válido o la contraseña actual es incorrecta.
- `409 Conflict`: nombre de usuario ocupado.

Se mantienen los errores `ApiError`. La actualización es transaccional: si falla una
validación no se cambia ninguno de los dos datos.

Los JWT nuevos incluyen un sello HMAC de la cuenta y de su hash BCrypt actual.
En cada petición se comprueba que siga vigente, además de la firma y caducidad del JWT.
Al cambiar las credenciales se genera un hash BCrypt nuevo, incluso si solo cambia el
nombre: los tokens anteriores dejan de servir y no se reactivan al recuperar un nombre
antiguo. El token no contiene la contraseña ni el hash BCrypt.

Al instalar esta actualización hay que volver a iniciar sesión en Flutter y WPF:
los tokens de la versión anterior no tienen ese sello. Los endpoints y la respuesta
del login conservan su formato. No se añaden tablas ni columnas.

En Flutter: **Ajustes → Usuario y contraseña**. Al guardar se limpia la sesión y las
solicitudes en memoria, y se vuelve al login. Un error conserva la sesión y permite
reintentar; cancelar o volver atrás no guarda cambios.

### GET /api/auth/me — respuesta 200 (PROFESOR)
```json
{
  "username": "user",
  "rol": "PROFESOR",
  "profesor": {
    "idProfesor": 1,
    "nombre": "Profesor",
    "apellidos": "De Prueba",
    "departamento": "Tecnologia",
    "especialidad": "Informatica",
    "telefono": "600123456"
  }
}
```

Usuario sin profesor enlazado (p. ej. `admin`): `{ "username": "admin", "rol": "ADMIN", "profesor": null }`.  
Sin token → `401 Unauthorized`.  
En una instalación sin usuarios, `DataSeeder` crea las dos cuentas de ejemplo y enlaza
el usuario profesor al profesor con id 1 (lo crea con datos de prueba si no existe).
Si ya hay usuarios, no recrea las cuentas iniciales ni restablece sus credenciales.

---

## Fichajes `/api/fichajes`

Solo el rol `PROFESOR`; sin token se devuelve `401` y un administrador recibe `403`.
El profesor se obtiene del usuario autenticado, no de un identificador enviado.

| Método | Ruta | Respuesta correcta |
|---|---|---|
| GET | `/api/fichajes/actual` | `200`: estado del fichaje propio |
| POST | `/api/fichajes/entrada` | `201`: entrada registrada |
| POST | `/api/fichajes/salida` | `200`: salida registrada |

Los POST no necesitan cuerpo. La API asigna identificador y horas.

Estado sin fichaje abierto:

```json
{ "fichado": false, "fichaje": null }
```

Estado con fichaje abierto (ejemplo ficticio):

```json
{
  "fichado": true,
  "fichaje": { "idFichaje": 7, "entrada": "2026-12-04T08:00:00Z", "salida": null }
}
```

La entrada y la salida devuelven el objeto `fichaje` del ejemplo, sin el envoltorio.
Una salida correcta contiene además `salida`, con su instante UTC. Flutter muestra
las horas en la zona local del dispositivo.

Solo puede haber un fichaje abierto por profesor. Una entrada duplicada o una salida
sin entrada devuelve `409` con `ApiError`. Se permiten varios intervalos en un día.
Un profesor sin cuenta enlazada a un profesor también recibe `409`.

Cerrar sesión o cerrar la app no registra una salida. El fichaje se recupera de la
base de datos al volver a entrar. No se cierra automáticamente al cambiar de día.

La tabla nueva es `fichajes`. Consulta la [guía de puesta en marcha y demostración](prueba_fichajes.md).

---

## Profesores `/api/profesores`

| Método | Ruta | Descripción | Rol |
|---|---|---|---|
| GET | `/api/profesores` | Lista todos los profesores (id, nombre, apellidos, departamento, especialidad) | ADMIN |
| GET | `/api/profesores/{id}` | Obtiene un profesor por id | ADMIN |
| POST | `/api/profesores` | Crea un profesor | ADMIN |
| PUT | `/api/profesores/{id}` | Actualiza un profesor | ADMIN |
| DELETE | `/api/profesores/{id}` | Elimina un profesor | ADMIN |
| POST | `/api/profesores/importar-xml` | Importa profesores nuevos desde un archivo XML, todo o nada | ADMIN |

### POST /api/profesores/importar-xml

Enviar `multipart/form-data` con un archivo en el campo `archivo`, usando el token
del administrador. El [formato y la demostración con Swagger](importacion_xml.md)
incluyen un XML con datos ficticios.

Respuesta `201 Created`:

```json
{ "importados": 2 }
```

- `400`: archivo ausente, vacío, malformado o con campos no válidos.
- `401`: falta un token válido.
- `403`: el usuario no es administrador.
- `409`: DNI repetido en el archivo o ya existente; no se guarda ningún profesor del archivo.
- `413`: archivo mayor que el límite de carga de Spring Boot (1 MB por defecto).
- `415`: la petición no utiliza `multipart/form-data`.

Los errores conservan el formato `ApiError`. No se admiten identificadores de profesor
en el XML: la base de datos los genera. No se actualizan profesores ni se crean cuentas.

---

## Grupos de alumnado `/api/grupos-alumnado`

| Método | Ruta | Descripción | Rol |
|---|---|---|---|
| GET | `/api/grupos-alumnado` | Lista todos los grupos | ADMIN |
| GET | `/api/grupos-alumnado/{codGrupo}` | Obtiene un grupo | ADMIN |
| POST | `/api/grupos-alumnado` | Crea un grupo | ADMIN |
| PUT | `/api/grupos-alumnado/{codGrupo}` | Actualiza un grupo | ADMIN |
| DELETE | `/api/grupos-alumnado/{codGrupo}` | Elimina un grupo | ADMIN |

---

## Sesiones de horario `/api/sesiones-horario`

| Método | Ruta | Descripción | Rol |
|---|---|---|---|
| GET | `/api/sesiones-horario` | Lista todas las sesiones | ADMIN |
| GET | `/api/sesiones-horario/{id}` | Obtiene una sesión | ADMIN |
| POST | `/api/sesiones-horario` | Crea una sesión (valida solapes) | ADMIN |
| PUT | `/api/sesiones-horario/{id}` | Actualiza una sesión | ADMIN |
| DELETE | `/api/sesiones-horario/{id}` | Elimina una sesión | ADMIN |

**Regla 3.4:** no se permite crear/actualizar una sesión si el profesor ya tiene otra sesión solapada ese día y horario (devuelve `409 Conflict`).

---

## Solicitudes de moscoso `/api/moscosos-solicitudes`

| Método | Ruta | Descripción | Rol |
|---|---|---|---|
| GET | `/api/moscosos-solicitudes` | ADMIN: todas las solicitudes. PROFESOR: solo las suyas | ADMIN, PROFESOR |
| GET | `/api/moscosos-solicitudes/{id}` | Obtiene una solicitud | ADMIN, PROFESOR (propia) |
| POST | `/api/moscosos-solicitudes` | Crea solicitud (estado siempre `PENDIENTE`). Un PROFESOR siempre la crea a su nombre: se ignora el profesor del cuerpo | ADMIN, PROFESOR |
| PUT | `/api/moscosos-solicitudes/{id}` | Actualiza datos de una solicitud | ADMIN, PROFESOR (propia y `PENDIENTE`) |
| **PATCH** | `/api/moscosos-solicitudes/{id}/estado` | Aprueba o rechaza una solicitud | **ADMIN** |
| DELETE | `/api/moscosos-solicitudes/{id}` | Elimina una solicitud | ADMIN, PROFESOR (propia y `PENDIENTE`) |

### PATCH estado — body

```json
{ "estado": "APROBADA" }
```

Valores válidos: `APROBADA`, `RECHAZADA`.  
Solo se puede resolver una solicitud en estado `PENDIENTE`.

**Regla 3.1:** fecha bloqueada en calendario → `409 Conflict`.  
**Regla 3.2:** mismo profesor, misma fecha → `409 Conflict`.  
**Regla 3.5:** capacidad diaria superada al aprobar → `409 Conflict`.

---

## Bloqueos de calendario `/api/bloqueos-calendario`

| Método | Ruta | Descripción | Rol |
|---|---|---|---|
| GET | `/api/bloqueos-calendario` | Lista todos los bloqueos | ADMIN, PROFESOR |
| POST | `/api/bloqueos-calendario` | Crea un bloqueo (tipo, fechaInicio, fechaFin) | ADMIN |
| PUT | `/api/bloqueos-calendario/{id}` | Actualiza un bloqueo | ADMIN |
| DELETE | `/api/bloqueos-calendario/{id}` | Elimina un bloqueo | ADMIN |

---

## Configuración `/api/configuracion`

| Método | Ruta | Descripción | Rol |
|---|---|---|---|
| GET | `/api/configuracion` | Lista todos los parámetros | ADMIN, PROFESOR |
| GET | `/api/configuracion/{clave}` | Obtiene un parámetro | ADMIN, PROFESOR |
| PUT | `/api/configuracion/{clave}` | Actualiza un parámetro | ADMIN |

Clave disponible: `capacidad_diaria` (valor por defecto: `5`).

---

## Consultas `/api/consultas`

| Método | Ruta | Descripción |
|---|---|---|
| GET | `/api/consultas/sesiones-por-dia` | Número de sesiones agrupadas por día de la semana (solo ADMIN) |

---

## Respuesta de error estándar

```json
{
  "timestamp": "2025-01-15T10:30:00",
  "status": 409,
  "error": "Conflict",
  "message": "El profesor ya tiene una solicitud para la fecha 2025-03-10.",
  "path": "/api/moscosos-solicitudes"
}
```

| Código | Causa |
|---|---|
| 400 | Datos inválidos o JSON malformado |
| 401 | No autenticado o credenciales inválidas |
| 403 | Sin permisos para el recurso |
| 404 | Recurso o ruta no encontrados |
| 409 | Regla de negocio o integridad de datos |
| 500 | Error interno (ver logs) |
