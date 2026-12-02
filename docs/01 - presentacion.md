# Presentación del proyecto

Somos Marcel, Raúl y Samuel, tres estudiantes de 2.º de Desarrollo de Aplicaciones Multiplataforma. En este proyecto intermodular trabajamos sobre las solicitudes de permiso por asuntos particulares del profesorado.

El punto de partida era un formulario en papel o escaneado. El profesor lo entrega a dirección y espera la respuesta. Queríamos que pudiera hacer la solicitud y ver su estado desde el móvil, y que dirección pudiera revisar los permisos de un día desde el ordenador.

El resultado es una aplicación móvil con Flutter, una de escritorio con WPF y una API de Spring Boot que guarda los datos de las dos. En esta versión, el profesor puede pedir un día, seguir el estado de su solicitud y anularla mientras esté pendiente. Dirección puede resolverla en WPF y gestionar los bloqueos del calendario. También integramos el fichaje en ambos clientes.

## El encargo y la entrega

El enunciado toma como referencia la Instrucción 1/2026 y el modelo de solicitud del 03/09/2026. A partir del encargo, [anotamos qué reglas cubre la aplicación](03%20%E2%80%93%20analisis-requisitos.md#cobertura-de-las-reglas-del-enunciado) y cuáles quedan por resolver, como el saldo por curso o la motivación de una denegación.

| Entregable | Dónde está en la memoria |
|---|---|
| Análisis de actores, requisitos y reglas | [Análisis de requisitos](03%20%E2%80%93%20analisis-requisitos.md) |
| Modelo E/R, tablas y datos de prueba | [Modelo de datos](06%20%E2%80%93%20modelo_datos.md) e [importación XML](08%20%E2%80%93%20desarrollo.md#importacion-xml) |
| Entregas y organización del código | [Evolución del proyecto](05%20%E2%80%93%20planificacion.md#como-fue-avanzando-el-proyecto) y [mapa de código](08%20%E2%80%93%20desarrollo.md#mapa-de-codigo-por-funcion) |
| Instalación, pruebas y demostración | [Puesta en marcha](11%20%E2%80%93%20puesta_marcha.md), [plan de pruebas](09%20%E2%80%93%20pruebas.md) y [guion de demostración](12%20%E2%80%93%20manuales.md#guion-para-la-demostracion) |
