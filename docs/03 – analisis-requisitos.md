# Análisis de requisitos

## Funcionalidades de esta entrega

| Profesorado · Flutter | Dirección · WPF |
|---|---|
| Iniciar sesión y consultar el perfil. | Iniciar sesión como administrador. |
| Solicitar permisos, consultar estados y anular pendientes. | Consultar, filtrar, aprobar y rechazar solicitudes. |
| Consultar calendario, bloqueos y avisos. | Consultar y gestionar bloqueos del calendario. |
| Registrar entrada y salida. | Consultar perfil y cambiar credenciales. |
| Cambiar tema y credenciales. | |

La API centraliza la gestión de datos, horarios, grupos y parámetros del sistema. El motivo opcional y el tipo de día forman parte del modelo de solicitudes.

## Reglas de negocio

El servidor comprueba duplicados y fechas bloqueadas al crear o modificar solicitudes. Al aprobar comprueba el estado pendiente y la capacidad diaria. El fichaje comprueba que exista una única entrada abierta por profesor.

## Alcance pendiente

Quedan por completar las reglas de saldo anual, plazos y días consecutivos, así como la motivación de denegaciones, el historial de cambios y los informes. Los resultados observados se recogen en el [apartado de pruebas](09%20%E2%80%93%20pruebas.md).
