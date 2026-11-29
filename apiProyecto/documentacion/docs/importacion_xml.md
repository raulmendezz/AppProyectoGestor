# Sprint 4: importación de profesores desde XML

## Qué resuelve

Permite dar de alta varios profesores a partir de un archivo, sin introducirlos uno
a uno. El formato se ha definido con los campos de la entidad y tabla `profesores`
actuales, porque el equipo no dispone de un XML externo del centro.

Solo importa profesores nuevos y solo lo puede hacer un administrador. No cambia
profesores existentes, sus relaciones, sus fichajes, sus solicitudes ni las cuentas
de acceso. Crear un profesor no crea automáticamente un usuario con contraseña.

El código conserva controlador → servicio → repositorio → base de datos. No añade
tablas, columnas, dependencias ni cambios a los endpoints existentes.

## Formato del archivo

El ejemplo completo está en `apiProyecto/ejemplos/profesores.xml` y contiene dos
profesores ficticios. Su estructura es:

```xml
<?xml version="1.0" encoding="UTF-8"?>
<profesores>
  <profesor>
    <nombre>Profesor Uno</nombre>
    <apellidos>Ejemplo Ficticio</apellidos>
    <dni>FICTICIO-XML-01</dni>
    <cp>00000</cp>
    <localidad>Localidad de prueba</localidad>
    <telefono>000000000</telefono>
    <direccion>Direccion ficticia 1</direccion>
    <cuerpo>Profesorado de prueba</cuerpo>
    <especialidad>Informática</especialidad>
    <departamento>Tecnología</departamento>
  </profesor>
</profesores>
```

Se repite `<profesor>` una vez por cada alta. Cada profesor necesita estos diez campos,
con los límites que ya tienen las columnas del proyecto:

| Campo | Máximo de caracteres |
|---|---:|
| `nombre` | 80 |
| `apellidos` | 100 |
| `dni` | 20 |
| `cp` | 10 |
| `localidad` | 100 |
| `telefono` | 20 |
| `direccion` | 160 |
| `cuerpo` | 80 |
| `especialidad` | 100 |
| `departamento` | 100 |

Todos son obligatorios y no pueden estar vacíos. Se eliminan los espacios de los
extremos y se conservan las tildes. Los campos pueden aparecer en cualquier orden.
Los comentarios y los valores CDATA se admiten. Para escribir `&` como texto, usar
`&amp;`. Se recomienda guardar el archivo como UTF-8; el lector respeta la codificación
declarada en la cabecera XML.

No se admite `idProfesor`, porque el identificador lo genera la BD. Se rechazan los
campos desconocidos, los campos repetidos, los atributos y las etiquetas anidadas
dentro de un campo. Este formato no utiliza espacios de nombres XML ni DTD.

La importación no añade reglas nuevas sobre el formato del DNI, teléfono o código
postal: conserva los campos de texto del modelo actual. Los identificadores del
ejemplo son deliberadamente ficticios.

## Regla acordada: todo o nada

Antes de insertar se lee y valida todo el archivo. Se comprueba que no haya un DNI
repetido dentro del XML ni en la base de datos; la comparación no distingue mayúsculas
y minúsculas.

Si hay un error, se rechaza el archivo completo. Si surge un conflicto de base de
datos al guardar, la transacción también revierte las inserciones anteriores de esa
carga. No se borra ni actualiza ningún profesor existente.

Repetir un XML ya importado devuelve un conflicto de DNI; no vuelve a crear esos
profesores. Los errores indican la posición del profesor o el campo afectado. Un
archivo XML vacío o sin ningún `<profesor>` también se rechaza.

El límite de archivo usa `spring.servlet.multipart.max-file-size`, igual que la carga
de Spring Boot: 1 MB por defecto. No se ha cambiado la configuración del proyecto.

## Cómo probarlo desde Swagger

Estos pasos escriben datos en la base a la que conecte la API. Para la demostración,
usar una instalación de pruebas y el archivo ficticio incluido. Durante el desarrollo
solo se han ejecutado pruebas aisladas con H2.

1. Arrancar manualmente la API actualizada en la instalación de pruebas.
2. Abrir `http://localhost:8080/swagger-ui.html`.
3. En `POST /api/auth/login`, usar la cuenta ADMIN y su contraseña actual. Copiar el
   valor `token` de la respuesta.
4. Pulsar **Authorize** y pegar el token. El esquema Bearer añade la cabecera de
   autenticación; no es necesario escribir la palabra `Bearer` en ese campo.
5. Abrir `POST /api/profesores/importar-xml` y pulsar **Try it out**.
6. En el campo `archivo`, seleccionar `apiProyecto/ejemplos/profesores.xml` y ejecutar.
7. Debe devolver `201` con `{"importados":2}`. En phpMyAdmin, tabla `profesores`, deben
   aparecer las dos filas nuevas y conservarse las anteriores.
8. Repetir la carga del mismo archivo: debe devolver `409` y no añadir filas.
9. En una copia del XML, quitar un campo obligatorio del segundo profesor. Debe
   devolver `400` sin importar ninguno de los dos.
10. Probar con una cuenta PROFESOR: debe devolver `403`.

No hace falta volver a importar el SQL ni cambiar las aplicaciones Flutter o WPF.
Los registros nuevos estarán disponibles en las consultas de profesores existentes.

## Dónde está cada parte

| Archivo | Responsabilidad |
|---|---|
| `ProfesorController.java` | Recibe el archivo del nuevo endpoint |
| `ProfesorImportacionService.java` | Lee XML, valida datos y guarda la carga en una transacción |
| `ProfesorRepository.java` | Comprueba DNI existentes y guarda las entidades |
| `ImportacionProfesoresDto.java` | Devuelve el número de profesores importados |
| `GlobalExceptionHandler.java` | Mantiene los errores `ApiError`, incluidos los de carga de archivos |
| `ProfesorImportacionXmlTest.java` | Pruebas aisladas con H2 y peticiones multipart simuladas |

El lector utiliza las clases XML incluidas en Java. Se desactivan DTD y accesos a
recursos externos: un archivo de profesores no necesita leer ficheros del equipo ni
conectarse a otras direcciones.

## Validación y explicación para la exposición

Las pruebas cubren importación correcta, todos los campos obligatorios y sus límites,
tildes, caracteres XML, codificación, duplicados, archivos incorrectos, permisos,
tamaño de archivo, descripción OpenAPI y conservación del CRUD JSON existente.

Una prueba provoca un fallo controlado con una restricción temporal creada únicamente
en H2. Comprueba que se revierten incluso las filas insertadas antes del fallo y
retira la restricción al terminar. No modifica el script SQL ni una base real.

Desde `apiProyecto`, en esta terminal con Java 25:

```powershell
.\mvnw.cmd "-Dmaven.compiler.proc=full" test
```

Para explicarlo al profesor: «El administrador carga un XML con varios profesores.
La API comprueba su estructura, los campos y que los DNI no estén repetidos. Solo si
todo es correcto guarda la carga completa; si falla algo, no queda una importación a
medias. Utilizamos la misma tabla de profesores que ya tenía el proyecto.»

Referencias técnicas: [carga multipart en Spring MVC](https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-controller/ann-methods/multipart-forms.html)
y [lectura XML segura con las clases de Java](https://docs.oracle.com/en/java/javase/17/security/java-api-xml-processing-jaxp-security-guide.html).
