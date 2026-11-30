# Presentación del proyecto

## Título y descripción

**Gestión digital de permisos por asuntos particulares.**

El proyecto responde a la necesidad de digitalizar las solicitudes de permisos del profesorado del IES Marcos Zaragoza. El procedimiento de partida utiliza formularios en papel o escaneados, que la dirección revisa para autorizar o denegar cada permiso.

La solución centraliza los datos en una API REST y ofrece dos clientes: una aplicación móvil desarrollada con Flutter y una aplicación de escritorio para Windows con WPF. Además de la gestión de permisos, incorpora el registro de entradas y salidas del profesorado.

## Objetivos

- Permitir que cada docente cree y consulte sus solicitudes y anule las pendientes.
- Facilitar a la dirección la consulta y resolución de solicitudes y el mantenimiento de bloqueos del calendario.
- Aplicar en el servidor las comprobaciones implementadas de fechas bloqueadas, duplicados, capacidad diaria y transiciones de estado.
- Compartir entre móvil y escritorio el estado de los permisos y del fichaje.
- Permitir cambiar las credenciales propias y la dirección del servidor desde los clientes.

El saldo de días, los plazos completos del procedimiento, la motivación de las resoluciones y la auditoría de cambios forman parte de los objetivos pendientes.

## Equipo de trabajo

| Nombre | Grupo |
|---|---|
| Marcel | 2.º DAM |
| Raúl | 2.º DAM |
| Samuel | 2.º DAM |

## Centro

IES Marcos Zaragoza, Villajoyosa (Alicante). Curso 2026/2027.

El curso y los integrantes han sido confirmados por el equipo. La planificación por sprints se mantiene como propuesta provisional; las fechas reales no coincidieron exactamente con las previstas.

## Referencias y alcance de la memoria

La propuesta inicial cita la Instrucción 1/2026 de la Dirección General de Personal Docente, el modelo de solicitud fechado el 03/09/2026, el diagrama E/R inicial y una propuesta de sprints.

La revisión de esta memoria se basa en los archivos de `apiProyecto`, `AppMovilFlutter`, `AppEscritorioWPF` y la configuración de MkDocs. No se aportan aquí los documentos normativos originales ni una validación de cumplimiento completo.

La documentación se organiza con MkDocs Material y puede generar un sitio estático. En esta copia no se incluye evidencia de una publicación vigente en GitHub Pages.
