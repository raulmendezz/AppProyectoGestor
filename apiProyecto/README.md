# Gestión Digital de Permisos - API REST

Proyecto Spring Boot 4, Java 17, Maven, Spring Data JPA, MySQL, Lombok y Swagger/OpenAPI.

## Base de datos

1. Instala e inicia MySQL.
2. Ejecuta `database/gestion_digital_permisos.sql` desde MySQL Workbench o phpMyAdmin.
3. Si tu usuario o contraseña no son `root` y vacía, configura las variables `DB_USERNAME` y `DB_PASSWORD`, o modifica `src/main/resources/application.properties`.

La aplicación también puede crear la base de datos si el usuario MySQL tiene permisos, por la opción `createDatabaseIfNotExist=true`.

El script usa `LECTIVO` y `NO_LECTIVO`, igual que el enum Java y los clientes. Sus instrucciones `CREATE TABLE IF NOT EXISTS` no actualizan tablas existentes. Si una instalación conserva `NO LECTIVO`, consulta [la revisión para instalaciones existentes](database/revision_tipo_lectivo.txt) antes de cambiar datos o restricciones.

## Ejecutar

Desde la carpeta `apiProyecto`:

```bash
./mvnw spring-boot:run
```

En Windows:

```powershell
.\mvnw.cmd spring-boot:run
```

Swagger: http://localhost:8080/swagger-ui.html

## Credenciales y fichajes

- [Cambiar usuario y contraseña propios (tarea #6)](documentacion/docs/prueba_cambio_credenciales.md).
- [Fichaje real del profesor desde Flutter (tarea #9)](documentacion/docs/prueba_fichajes.md).
- [Contrato de los endpoints](documentacion/docs/api.md).

La tarea #6 conserva la tabla `usuarios`. Al actualizar la API hay que volver a iniciar
sesión en los clientes para obtener los tokens nuevos.

La tarea #9 añade la tabla `fichajes`. El script SQL incluye solo un bloque nuevo para
ella; no borra datos ni altera las tablas anteriores. Con la configuración actual
`spring.jpa.hibernate.ddl-auto=update`, la API intentará crear la tabla que falte cuando
se arranque. No hace falta borrar la base ni reimportar todo el script.

## Importación XML de profesores (Sprint 4)

Un administrador puede cargar profesores nuevos mediante `POST /api/profesores/importar-xml`.
La importación utiliza los campos actuales del modelo y es completa o nada: cualquier
dato inválido o DNI duplicado rechaza el archivo sin guardar registros parciales.
No actualiza profesores existentes ni crea usuarios o contraseñas.

- [XML ficticio de ejemplo](ejemplos/profesores.xml).
- [Formato, prueba con Swagger y explicación para la exposición](documentacion/docs/importacion_xml.md).

La funcionalidad utiliza la tabla `profesores` existente, sin cambios de esquema ni
dependencias nuevas. Las funciones actuales de Flutter y WPF se conservan.

## Endpoints

- `/api/bloqueos-calendario`
- `/api/profesores`
- `/api/grupos-alumnado`
- `/api/sesiones-horario`
- `/api/moscosos-solicitudes`
- `/api/consultas/sesiones-por-dia` (consulta SQL nativa mediante EntityManager)

Cada recurso CRUD dispone de GET de colección, GET por ID, POST, PUT por ID y DELETE por ID.

## Relaciones modeladas a partir del diagrama

- Un profesor puede estar asociado a varios grupos.
- Un grupo puede tener varias sesiones de horario.
- Un profesor puede impartir varias sesiones.
- Un profesor puede registrar varias solicitudes de moscoso.

## Decisiones pendientes de confirmar del diagrama

- `CONFIGURACION` aparece sin atributos ni relaciones legibles. No se crea una tabla ficticia hasta conocer sus campos.
- El diagrama no muestra identificadores independientes para PROFESOR, SESION HORARIO ni MOSCOSOS SOLICITUDES. Se han añadido claves autoincrementales para permitir referencias estables; `dni` queda como único y `cod_grupo` como clave primaria natural.
- Se interpreta `tipo lectivo / no lectivo` como el campo `tipoLectivo` con valores `LECTIVO` o `NO_LECTIVO`.
- Los tipos SQL se han inferido de los nombres y uso de los atributos; deben validarse con los requisitos funcionales del centro.
