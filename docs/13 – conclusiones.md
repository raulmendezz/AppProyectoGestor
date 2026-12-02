# Conclusiones y mejoras futuras

Empezamos con unas pantallas en Flutter. El avance más claro llegó al conectar las dos aplicaciones. Ahora podemos pedir un día desde el móvil, resolver la solicitud desde el ordenador y volver a verla con el estado actualizado en Flutter. El fichaje también se comparte. Una entrada que se abre en una aplicación se puede cerrar desde la otra.

## Qué aprendimos al juntar las aplicaciones

- **Las comprobaciones de un permiso tienen que estar en la API.** El calendario ayuda a elegir una fecha, y el servidor comprueba si el día está bloqueado o ya existe una solicitud del mismo profesor.
- **Un fallo de conexión puede dejar dudas sobre qué se ha guardado.** Si falla el envío de un fichaje, la aplicación vuelve a consultar el estado antes de dejar que el profesor lo intente de nuevo.
- **El enunciado necesita decisiones que afectan a los datos.** Por ejemplo, podemos configurar una capacidad diaria, pero calcularla por plantilla y por turnos requiere guardar esos datos y acordar cómo repartir el cupo.

## Qué haríamos después

1. Probar de principio a fin las solicitudes, los bloqueos, el fichaje y la carga XML con una base de pruebas. Dejar anotados los resultados en el [plan de pruebas](09%20%E2%80%93%20pruebas.md).
2. Completar las reglas de saldo, plazos y días consecutivos. Añadir la motivación y el historial de las resoluciones para poder explicar qué se decidió y quién lo hizo.
3. Revisar qué ocurre si dos administradores aprueban al mismo tiempo con un solo hueco disponible. Completar después la importación de grupos y horarios y las consultas que necesita dirección.

La [tabla de requisitos del enunciado](03%20%E2%80%93%20analisis-requisitos.md#cobertura-de-las-reglas-del-enunciado) recoge el resto de trabajo pendiente.
