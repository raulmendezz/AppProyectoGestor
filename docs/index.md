# Documentación del proyecto

**Gestión digital de permisos por asuntos particulares**  
IES Marcos Zaragoza, Villajoyosa (Alicante) · Proyecto Intermodular, 2.º DAM · Curso 2026/2027

Equipo: Marcel, Raúl y Samuel.

## Estado de esta documentación

Revisión del código y de la configuración disponible a **30 de noviembre de 2026**.

El proyecto reúne una API REST con Spring Boot, una aplicación móvil Flutter y un cliente de escritorio WPF. Permite solicitar permisos, consultar su estado y registrar entradas y salidas del profesorado. La dirección utiliza WPF o la API para resolver solicitudes y mantener los bloqueos del calendario.

Esta memoria describe las funciones presentes en el código. Los requisitos iniciales que aún no tienen implementación se identifican como pendientes; la referencia a la Instrucción 1/2026 expresa el contexto del proyecto, sin acreditar una validación normativa completa.

El equipo ha confirmado el curso 2026/2027 y el carácter provisional de la planificación por sprints. Sus fechas previstas no coinciden exactamente con las fechas reales de desarrollo.

## Guía de lectura

| Apartado | Contenido |
|---|---|
| [Presentación](01%20-%20presentacion.md) | Objetivo, equipo y alcance de la memoria |
| [Caracterización](02%20%E2%80%93%20caracterizacion.md) | Problema, interesados y alcance actual |
| [Análisis de requisitos](03%20%E2%80%93%20analisis-requisitos.md) | Funciones, reglas implementadas y criterios de aceptación |
| [Diseño de la solución](04%20%E2%80%93%20diseno-solucion.md) | Flujos e interfaces de los dos clientes |
| [Planificación](05%20%E2%80%93%20planificacion.md) | Calendario propuesto y seguimiento de entregables |
| [Modelo de datos](06%20%E2%80%93%20modelo_datos.md) | Ocho entidades, relaciones y diferencias entre JPA y SQL |
| [Arquitectura](07%20%E2%80%93%20arquitectura.md) | Tecnologías y organización de las aplicaciones |
| [Desarrollo](08%20%E2%80%93%20desarrollo.md) | Estructura real, endpoints y decisiones de implementación |
| [Pruebas](09%20%E2%80%93%20pruebas.md) | Evidencias disponibles y casos que deben ejecutarse |
| [Seguridad](10%20%E2%80%93%20seguridad.md) | Permisos, credenciales y tratamiento de los datos |
| [Puesta en marcha](11%20%E2%80%93%20puesta_marcha.md) | Preparación de la base de datos, API, clientes y MkDocs |
| [Manuales](12%20%E2%80%93%20manuales.md) | Uso por profesorado, dirección y administración |
| [Conclusiones](13%20%E2%80%93%20conclusiones.md) | Resultados, limitaciones y mejoras pendientes |

## Funciones por cliente

| Función | Flutter | WPF |
|---|---|---|
| Inicio de sesión y perfil | Sí | Sí |
| Solicitudes propias del profesor y anulación de pendientes | Sí | Sí |
| Motivo opcional de la solicitud | Sin formulario ni visualización | Sí, hasta 200 caracteres |
| Resolución de solicitudes y filtros por profesor y fecha | Sin interfaz de gestión | Sí, ADMIN |
| Consulta de bloqueos | Sí | Sí |
| Crear, editar y borrar bloqueos | Sin interfaz de gestión | Sí, ADMIN |
| Fichar y desfichar | Sí, PROFESOR | Sí, PROFESOR |
| Cambiar credenciales y servidor | Sí | Sí |
| Avisos de solicitudes resueltas y bloqueos próximos | Sí | Sin pantalla propia |
| Modo oscuro | Sí | Sin ajuste equivalente |

La API y la base de datos son compartidas. Los cambios realizados en un cliente se consultan desde el otro al actualizar los datos; no hay sincronización mediante notificaciones en tiempo real.

## Cómo mantener esta base documental

Los identificadores RF, CU y P permiten relacionar requisitos, casos de uso y pruebas. Se conservan cuando una función evoluciona; los identificadores nuevos se añaden sin renumerar los anteriores.

| Si cambia… | Fuente que debe contrastarse | Apartados que deben revisarse |
|---|---|---|
| Una función o pantalla | `AppMovilFlutter/lib` y `AppEscritorioWPF/Views` | Requisitos, diseño, desarrollo, manuales y tabla de funciones de esta página |
| Una ruta o regla de acceso | Paquetes `controller`, `service` y `security` de la API | Requisitos, desarrollo, seguridad y pruebas |
| Una entidad o restricción | Paquete `model`, repositorios y `apiProyecto/database` | Modelo de datos, desarrollo e instalación |
| Una dependencia o parámetro | `pom.xml`, `pubspec.yaml`, `.csproj` y `application.properties` | Arquitectura e instalación |
| Una entrega o prueba ejecutada | Registro del equipo y evidencia de ejecución | Planificación y pruebas |

En cada actualización se indica qué está implementado, qué sigue pendiente y qué se ha probado realmente. Las mejoras propuestas no se consideran entregas realizadas ni requisitos aprobados por el centro. Las fechas reales y el reparto individual se incorporarán cuando el equipo aporte sus registros.
