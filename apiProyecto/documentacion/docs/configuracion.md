# Variables de Entorno

La aplicación no tiene credenciales hardcodeadas. Configura las siguientes variables antes de arrancar.

## Variables obligatorias

| Variable | Descripción | Ejemplo |
|---|---|---|
| `DB_URL` | URL JDBC de la base de datos | `jdbc:mysql://localhost:3306/gestion_digital_permisos?createDatabaseIfNotExist=true&useSSL=false&serverTimezone=Europe/Madrid` |
| `DB_USERNAME` | Usuario de la base de datos | `root` |
| `DB_PASSWORD` | Contraseña de la base de datos | `miPassword123` |

## Variables de Sprint 3 (JWT)

| Variable | Descripción | Por defecto |
|---|---|---|
| `JWT_SECRET` | Clave secreta HS256 (obligatoria, mínimo 32 caracteres) | — |
| `JWT_EXPIRACION_MINUTOS` | Tiempo de vida del token en minutos | `60` |
| `ADMIN1_USERNAME` | Username del administrador inicial | `admin` |
| `ADMIN1_PASSWORD` | Contraseña del administrador (texto plano o bcrypt `$2...`) | — |
| `USER1_USERNAME` | Username del usuario PROFESOR inicial | `user` |
| `USER1_PASSWORD` | Contraseña del usuario PROFESOR (texto plano o bcrypt `$2...`) | — |

Las cuentas iniciales se crean solo si la tabla `usuarios` está vacía. Si ya hay
usuarios, reiniciar la API o cambiar estas variables no restablece sus nombres ni
contraseñas. Así, una cuenta renombrada no reaparece con su nombre original.

Para cambiar las credenciales propias se utiliza `PUT /api/auth/credenciales`,
también disponible desde Ajustes en Flutter. Véase [la documentación de autenticación](api.md).

!!! warning "Nunca subas estos valores al repositorio"
    Usa un fichero `.env` o las variables de entorno del servidor. El `.gitignore` ya excluye `.env` y `application-local.properties`.

## Valores por defecto (solo para desarrollo local)

Si no se definen las variables de entorno, la aplicación usa estos valores de fallback definidos en `application.properties`:

```
DB_URL     → jdbc:mysql://localhost:3306/gestion_digital_permisos?...
DB_USERNAME → root
DB_PASSWORD → (vacío)
```

## Configuración dinámica (tabla CONFIGURACION)

Algunos parámetros se pueden ajustar en caliente sin reiniciar la aplicación:

| Clave | Valor por defecto | Descripción |
|---|---|---|
| `capacidad_diaria` | `5` | Número máximo de solicitudes aprobadas por día |

Modifica este valor con:
```
PUT /api/configuracion/capacidad_diaria
{ "clave": "capacidad_diaria", "valor": "10" }
```
