using System.ComponentModel;
using System.IO;
using System.Reflection;
using System.Text.Json;
using System.Text.RegularExpressions;
using System.Windows;
using System.Windows.Controls;
using System.Windows.Media;
using System.Windows.Media.Imaging;
using System.Windows.Markup;
using System.Xml.Linq;
using AppEscritorioGestor;

namespace PruebasWpf;

// Comprobaciones ejecutables sin paquetes de pruebas ni ventanas visibles.
internal static class Program
{
    private static ApiSimulada _api = null!;
    private static string _capturas = "";
    private static int _correctas;

    [STAThread]
    public static int Main(string[] args)
    {
        string ajustesAnteriores = Environment.GetEnvironmentVariable("LOCALAPPDATA") ?? "";
        string temporal = Path.Combine(Path.GetTempPath(), "PruebasWpf-" + Guid.NewGuid().ToString("N"));
        Directory.CreateDirectory(Path.Combine(temporal, "AppEscritorioGestor"));
        _capturas = args.Length == 0 ? Path.Combine(temporal, "capturas") : Path.GetFullPath(args[0]);
        Directory.CreateDirectory(_capturas);
        using var api = new ApiSimulada();
        _api = api;
        File.WriteAllText(Path.Combine(temporal, "AppEscritorioGestor", "ajustes.json"),
            JsonSerializer.Serialize(new { servidor = api.Url }));
        Environment.SetEnvironmentVariable("LOCALAPPDATA", temporal);
        // Carga los estilos reales, sin ejecutar el arranque ni abrir la ventana principal.
        var app = new Application { ShutdownMode = ShutdownMode.OnExplicitShutdown };
        XNamespace presentacion = "http://schemas.microsoft.com/winfx/2006/xaml/presentation";
        var xaml = XDocument.Load(Path.Combine(AppContext.BaseDirectory, "RecursosAplicacion.xaml"));
        var recursos = new XElement(presentacion + "ResourceDictionary",
            new XAttribute(XNamespace.Xmlns + "x", "http://schemas.microsoft.com/winfx/2006/xaml"),
            xaml.Root!.Element(presentacion + "Application.Resources")!.Nodes());
        app.Resources = (ResourceDictionary)XamlReader.Parse(recursos.ToString());
        FrameworkElement.LanguageProperty.OverrideMetadata(typeof(FrameworkElement),
            new FrameworkPropertyMetadata(XmlLanguage.GetLanguage("es-ES")));
        app.Startup += async (_, _) =>
        {
            try
            {
                Exigir(ApiCliente.UrlBase == api.Url, "El cliente de pruebas debe apuntar exclusivamente al servidor simulado.");
                await EjecutarAsync();
                Exigir(api.Errores.IsEmpty, "El servidor simulado ha registrado un error.");
                Console.WriteLine($"RESULTADO: {_correctas} comprobaciones correctas, 0 fallos.");
                app.Shutdown(0);
            }
            catch (Exception ex)
            {
                Console.Error.WriteLine(ex);
                app.Shutdown(1);
            }
        };
        try { return app.Run(); }
        finally { Environment.SetEnvironmentVariable("LOCALAPPDATA", ajustesAnteriores); }
    }

    private static async Task EjecutarAsync()
    {
        await Caso("Contrato HTTP de consulta, entrada y salida", async () =>
        {
            await EntrarAsync();
            Exigir(await ApiCliente.ObtenerFichajeActualAsync() == null, "Sin entrada debe devolver null.");
            var entrada = await ApiCliente.FicharAsync();
            Exigir(entrada.Id == 4294967300L && entrada.Salida == null && entrada.Entrada.Offset == TimeSpan.Zero, "Debe leer identificador largo e instante UTC.");
            Exigir((await ApiCliente.ObtenerFichajeActualAsync())!.Id == entrada.Id, "Debe recuperar la entrada existente.");
            Exigir((await ApiCliente.DesficharAsync()).Salida != null, "Debe leer la salida.");
            foreach (var peticion in _api.Peticiones.Where(p => p.Ruta.StartsWith("/api/fichajes/")))
            {
                Exigir(peticion.Cuerpo.Length == 0, "No se envían horas ni profesor.");
                Exigir(peticion.Cabeceras["Authorization"] == "Bearer token-ficticio-wpf", "Debe enviar el token.");
            }
        });

        await Caso("Credenciales: PUT y omisión de campos sin modificar", async () =>
        {
            await EntrarAsync();
            await ApiCliente.CambiarCredencialesAsync(" clave actual ", nuevoUsername: "otro_docente");
            using var json = JsonDocument.Parse(_api.Peticiones.Last().Cuerpo);
            Exigir(_api.Peticiones.Last().Metodo == "PUT", "Debe usar PUT.");
            Exigir(_api.Peticiones.Last().Cabeceras["Authorization"] == "Bearer token-ficticio-wpf", "Debe autenticar el cambio de credenciales.");
            Exigir(json.RootElement.GetProperty("passwordActual").GetString() == " clave actual ", "Debe conservar espacios de la contraseña.");
            Exigir(!json.RootElement.TryGetProperty("nuevaPassword", out _), "Debe omitir nuevaPassword.");
            await ApiCliente.CambiarCredencialesAsync("clave", nuevaPassword: " nueva clave ");
            using var soloClave = JsonDocument.Parse(_api.Peticiones.Last().Cuerpo);
            Exigir(!soloClave.RootElement.TryGetProperty("nuevoUsername", out _), "Debe omitir nuevoUsername.");
            Exigir(soloClave.RootElement.GetProperty("nuevaPassword").GetString() == " nueva clave ", "Debe conservar la nueva contraseña literalmente.");
        });

        await Caso("Errores HTTP conservan mensaje y código", async () =>
        {
            await EntrarAsync();
            _api.Responder = _ => Task.FromResult(Respuesta.Json(409, new { message = "Nombre de usuario ocupado.", status = 409 }));
            try { await ApiCliente.CambiarCredencialesAsync("clave", nuevoUsername: "ocupado"); throw new Exception("Debía rechazar el cambio."); }
            catch (ApiException ex) { Exigir(ex.Codigo == 409 && ex.Message == "Nombre de usuario ocupado.", "Debe traducir el error de la API."); }
            Exigir(ApiCliente.Token != null, "Un error de cambio no debe cerrar la sesión.");
        });

        await Caso("Respuesta de fichaje malformada no se acepta como éxito", async () =>
        {
            await EntrarAsync();
            _api.Responder = _ => Task.FromResult(new Respuesta(200, "{\"fichado\":true}"));
            try { await ApiCliente.ObtenerFichajeActualAsync(); throw new Exception("Debía rechazar el estado incompleto."); }
            catch (ApiException ex) { Exigir(ex.Message.Contains("no válido"), "Debe mostrar un error comprensible."); }
        });

        await Caso("Inicio conserva navegación, saludo y reloj", async () =>
        {
            await EntrarAsync();
            var vista = new HomeView();
            Activar(vista);
            try
            {
                await Esperar(() => Control<Button>(vista, "FicharBoton").IsEnabled);
                Exigir(Control<TextBlock>(vista, "SaludoTextBlock").Text == "Hola, Profesor", "Debe conservar el saludo.");
                Exigir(Regex.IsMatch(Control<TextBlock>(vista, "HoraTextBlock").Text, @"^\d{2}:\d{2}:\d{2}$"), "Debe mostrar el reloj.");
                string? destino = null;
                vista.DestinoSolicitado += (_, valor) => destino = valor;
                Pulsar(vista, "PermisosBoton");
                Exigir(destino == "Permisos", "La tarjeta de permisos debe seguir navegando.");
                Capturar(vista, "inicio-profesor.png", 960, 700);
                string hora = Control<TextBlock>(vista, "HoraTextBlock").Text;
                await Esperar(() => Control<TextBlock>(vista, "HoraTextBlock").Text != hora, 2500);
            }
            finally { Desactivar(vista); }
        });

        await Caso("Fichar y desfichar actualizan el botón tras confirmar la API", async () =>
        {
            await EntrarAsync();
            var vista = new HomeView();
            Activar(vista);
            try
            {
                await Esperar(() => Control<Button>(vista, "FicharBoton").IsEnabled);
                Pulsar(vista, "FicharBoton");
                await Esperar(() => Control<Button>(vista, "FicharBoton").IsEnabled && Contenido(vista) == "Desfichar");
                Exigir(Control<TextBlock>(vista, "MensajeFichajeTextBlock").Text == "Entrada registrada.", "Debe confirmar entrada.");
                Pulsar(vista, "FicharBoton");
                await Esperar(() => Control<Button>(vista, "FicharBoton").IsEnabled && Contenido(vista) == "Fichar");
                Exigir(Control<TextBlock>(vista, "MensajeFichajeTextBlock").Text == "Salida registrada.", "Debe confirmar salida.");
            }
            finally { Desactivar(vista); }
        });

        await Caso("Inicio recupera el fichaje al volver y al activar la ventana", async () =>
        {
            await EntrarAsync();
            _api.Fichado = true;
            var vista = new HomeView();
            Activar(vista);
            try
            {
                await Esperar(() => Control<Button>(vista, "FicharBoton").IsEnabled);
                Exigir(Contenido(vista) == "Desfichar", "Debe recuperar la entrada guardada.");
                _api.Fichado = false;
                Invocar(vista, "Ventana_Activated", null, EventArgs.Empty);
                await Esperar(() => Control<Button>(vista, "FicharBoton").IsEnabled && Contenido(vista) == "Fichar");
            }
            finally { Desactivar(vista); }
        });

        await Caso("Administrador sin botones ni consultas de fichaje", async () =>
        {
            await EntrarAsync(admin: true);
            var vista = new HomeView();
            Activar(vista);
            try
            {
                await Task.Delay(50);
                Exigir(Control<StackPanel>(vista, "FichajeStackPanel").Visibility == Visibility.Collapsed, "El administrador no debe fichar.");
                Exigir(!_api.Peticiones.Any(p => p.Ruta.StartsWith("/api/fichajes/")), "No debe consultar el fichaje de un administrador.");
                Capturar(vista, "inicio-admin.png", 960, 700);
            }
            finally { Desactivar(vista); }
        });

        await Caso("Doble pulsación no duplica el envío", async () =>
        {
            await EntrarAsync();
            var vista = new HomeView();
            Activar(vista);
            var respuesta = new TaskCompletionSource<Respuesta>();
            try
            {
                await Esperar(() => Control<Button>(vista, "FicharBoton").IsEnabled);
                _api.Responder = peticion => peticion.Metodo == "POST" ? respuesta.Task : Task.FromResult(_api.RespuestaPredeterminada(peticion));
                Pulsar(vista, "FicharBoton");
                Pulsar(vista, "FicharBoton");
                await Esperar(() => _api.Peticiones.Any(p => p.Ruta == "/api/fichajes/entrada"));
                Exigir(_api.Peticiones.Count(p => p.Ruta == "/api/fichajes/entrada") == 1, "Solo debe enviar una entrada.");
                Exigir(!Control<Button>(vista, "ActualizarFichajeBoton").IsEnabled, "No debe refrescar mientras guarda.");
                respuesta.TrySetResult(Respuesta.Json(201, ApiSimulada.Registro()));
                await Esperar(() => Control<Button>(vista, "FicharBoton").IsEnabled);
            }
            finally { respuesta.TrySetResult(Respuesta.Json(201, ApiSimulada.Registro())); Desactivar(vista); }
        });

        await Caso("Un conflicto exige refrescar antes de volver a enviar", async () =>
        {
            await EntrarAsync();
            var vista = new HomeView();
            Activar(vista);
            try
            {
                await Esperar(() => Control<Button>(vista, "FicharBoton").IsEnabled);
                _api.Responder = peticion => Task.FromResult(peticion.Metodo == "POST"
                    ? Respuesta.Json(409, new { message = "Ya existe una entrada abierta." }) : _api.RespuestaPredeterminada(peticion));
                Pulsar(vista, "FicharBoton");
                await Esperar(() => Control<TextBlock>(vista, "MensajeFichajeTextBlock").Visibility == Visibility.Visible);
                Exigir(!Control<Button>(vista, "FicharBoton").IsEnabled, "Un fallo deja el estado pendiente de consultar.");
                _api.Fichado = true;
                Pulsar(vista, "ActualizarFichajeBoton");
                await Esperar(() => Control<Button>(vista, "FicharBoton").IsEnabled && Contenido(vista) == "Desfichar");
                Exigir(_api.Peticiones.Count(p => p.Metodo == "POST" && p.Ruta.StartsWith("/api/fichajes/")) == 1, "No debe repetir el POST al actualizar.");
            }
            finally { Desactivar(vista); }
        });

        await Caso("Respuesta pendiente de una vista anterior no cambia la nueva", async () =>
        {
            await EntrarAsync();
            var respuesta = new TaskCompletionSource<Respuesta>();
            _api.Responder = peticion => peticion.Ruta == "/api/fichajes/actual" ? respuesta.Task : Task.FromResult(_api.RespuestaPredeterminada(peticion));
            var anterior = new HomeView();
            Activar(anterior);
            await Esperar(() => _api.Peticiones.Any(p => p.Ruta == "/api/fichajes/actual"));
            Desactivar(anterior);
            _api.Responder = null;
            var nueva = new HomeView();
            Activar(nueva);
            try
            {
                await Esperar(() => Control<Button>(nueva, "FicharBoton").IsEnabled);
                respuesta.TrySetResult(Respuesta.Json(200, new { fichado = true, fichaje = ApiSimulada.Registro() }));
                await Task.Delay(50);
                Exigir(Contenido(nueva) == "Fichar", "Debe mantener el estado obtenido por la vista nueva.");
            }
            finally { respuesta.TrySetResult(Respuesta.Json(200, new { fichado = false, fichaje = (object?)null })); Desactivar(nueva); }
        });

        await Caso("Formulario valida contraseña actual, cambio y confirmación", async () =>
        {
            await EntrarAsync();
            var ventana = new CredencialesFormWindow();
            try
            {
                Exigir(Control<TextBox>(ventana, "UsuarioTextBox").Text == "docente_prueba", "Debe mostrar el usuario actual.");
                Pulsar(ventana, "GuardarBoton");
                Exigir(Control<TextBlock>(ventana, "ErrorTextBlock").Text.Contains("actual"), "Debe exigir la contraseña actual.");
                Control<PasswordBox>(ventana, "ActualPasswordBox").Password = "clave_actual";
                Pulsar(ventana, "GuardarBoton");
                Exigir(Control<TextBlock>(ventana, "ErrorTextBlock").Text.Contains("Cambia"), "Debe exigir un cambio.");
                Control<PasswordBox>(ventana, "NuevaPasswordBox").Password = "nueva_clave";
                Pulsar(ventana, "GuardarBoton");
                Exigir(Control<TextBlock>(ventana, "ErrorTextBlock").Text.Contains("no coinciden"), "Debe exigir confirmación.");
                Exigir(!_api.Peticiones.Any(p => p.Metodo == "PUT"), "No debe enviar datos inválidos.");
                Capturar((FrameworkElement)ventana.Content, "credenciales.png", 500, 610);
            }
            finally { ventana.Close(); }
        });

        await Caso("Formulario valida longitud UTF-8 de la contraseña", async () =>
        {
            await EntrarAsync();
            var ventana = new CredencialesFormWindow();
            try
            {
                Control<PasswordBox>(ventana, "ActualPasswordBox").Password = "clave_actual";
                string larga = string.Concat(Enumerable.Repeat("é", 37));
                Control<PasswordBox>(ventana, "NuevaPasswordBox").Password = larga;
                Control<PasswordBox>(ventana, "ConfirmacionPasswordBox").Password = larga;
                Pulsar(ventana, "GuardarBoton");
                Exigir(Control<TextBlock>(ventana, "ErrorTextBlock").Text.Contains("72 bytes"), "Debe validar bytes, no solo caracteres.");
                Exigir(!_api.Peticiones.Any(p => p.Metodo == "PUT"), "No debe enviar la contraseña demasiado larga.");
            }
            finally { ventana.Close(); }
        });

        await Caso("Mostrar contraseñas conserva el texto y ocultarlas limpia los campos visibles", async () =>
        {
            await EntrarAsync();
            var ventana = new CredencialesFormWindow();
            try
            {
                Control<PasswordBox>(ventana, "ActualPasswordBox").Password = " clave_actual ";
                var mostrar = Control<CheckBox>(ventana, "MostrarContrasenasCheckBox");
                mostrar.IsChecked = true;
                Exigir(Control<TextBox>(ventana, "ActualVisibleTextBox").Text == " clave_actual ", "Debe conservar los espacios.");
                Control<TextBox>(ventana, "ActualVisibleTextBox").Text = "otra_clave";
                mostrar.IsChecked = false;
                Exigir(Control<PasswordBox>(ventana, "ActualPasswordBox").Password == "otra_clave", "Debe recuperar el texto editado.");
                Exigir(Control<TextBox>(ventana, "ActualVisibleTextBox").Text.Length == 0, "Debe limpiar la copia visible.");
            }
            finally { ventana.Close(); }
        });

        await Caso("Error de credenciales conserva la sesión y permite reintentar", async () =>
        {
            await EntrarAsync();
            _api.Responder = _ => Task.FromResult(Respuesta.Json(401, new { message = "La contraseña actual no es correcta." }));
            var ventana = PrepararCambioUsuario();
            try
            {
                Pulsar(ventana, "GuardarBoton");
                await Esperar(() => Control<Button>(ventana, "GuardarBoton").IsEnabled);
                Exigir(!ventana.CredencialesGuardadas && Sesion.Usuario != null && ApiCliente.Token != null, "Debe conservar la sesión.");
                Exigir(Control<TextBlock>(ventana, "ErrorTextBlock").Text.Contains("no es correcta"), "Debe mostrar el mensaje de la API.");
                Exigir(Control<PasswordBox>(ventana, "ActualPasswordBox").Password.Length == 0, "Debe limpiar la contraseña actual.");
            }
            finally { ventana.Close(); }
        });

        await Caso("Guardar usuario omite la nueva contraseña y limpia los campos al cerrar", async () =>
        {
            await EntrarAsync();
            var ventana = PrepararCambioUsuario();
            Pulsar(ventana, "GuardarBoton");
            await Esperar(() => ventana.CredencialesGuardadas);
            using var json = JsonDocument.Parse(_api.Peticiones.Last().Cuerpo);
            Exigir(json.RootElement.GetProperty("nuevoUsername").GetString() == "otro_docente", "Debe recortar el nombre de usuario.");
            Exigir(!json.RootElement.TryGetProperty("nuevaPassword", out _), "Debe conservar la contraseña al cambiar solo usuario.");
            Exigir(Control<PasswordBox>(ventana, "ActualPasswordBox").Password.Length == 0, "Debe limpiar la contraseña al cerrar.");
        });

        await Caso("Guardar contraseña conserva los espacios y omite el usuario", async () =>
        {
            await EntrarAsync();
            var ventana = new CredencialesFormWindow();
            Control<PasswordBox>(ventana, "ActualPasswordBox").Password = " clave_actual ";
            string nueva = " " + string.Concat(Enumerable.Repeat("é", 35)) + " ";
            Control<PasswordBox>(ventana, "NuevaPasswordBox").Password = nueva;
            Control<PasswordBox>(ventana, "ConfirmacionPasswordBox").Password = nueva;
            Pulsar(ventana, "GuardarBoton");
            await Esperar(() => ventana.CredencialesGuardadas);
            using var json = JsonDocument.Parse(_api.Peticiones.Last().Cuerpo);
            Exigir(!json.RootElement.TryGetProperty("nuevoUsername", out _), "Debe omitir el usuario si no cambia.");
            Exigir(json.RootElement.GetProperty("nuevaPassword").GetString() == nueva, "Debe admitir 72 bytes UTF-8 y conservar los espacios.");
        });

        await Caso("Mientras guarda credenciales bloquea cierre y doble envío", async () =>
        {
            await EntrarAsync();
            var respuesta = new TaskCompletionSource<Respuesta>();
            _api.Responder = _ => respuesta.Task;
            var ventana = PrepararCambioUsuario();
            try
            {
                Pulsar(ventana, "GuardarBoton");
                Pulsar(ventana, "GuardarBoton");
                await Esperar(() => _api.Peticiones.Any(p => p.Metodo == "PUT"));
                Exigir(_api.Peticiones.Count(p => p.Metodo == "PUT") == 1, "Debe enviar una sola vez.");
                var cierre = new CancelEventArgs();
                Invocar(ventana, "CredencialesFormWindow_Closing", null, cierre);
                Exigir(cierre.Cancel && !Control<Button>(ventana, "CancelarBoton").IsEnabled, "Debe impedir cancelar mientras guarda.");
                respuesta.TrySetResult(new Respuesta(204, ""));
                await Esperar(() => ventana.CredencialesGuardadas);
            }
            finally { respuesta.TrySetResult(new Respuesta(204, "")); }
        });

        await Caso("Ajustes avisa a la ventana principal para limpiar sesión y volver al login", async () =>
        {
            await EntrarAsync();
            Sesion.Solicitudes.Add(new SolicitudPermiso());
            Sesion.Bloqueos.Add(new BloqueoCalendario());
            var principal = new MainWindow();
            try
            {
                Invocar(principal, "MostrarAjustes");
                var contenido = Control<ContentControl>(principal, "ContenidoPrincipalContentControl");
                var ajustes = (AjustesView)contenido.Content;
                var evento = (EventHandler?)typeof(AjustesView).GetField("CredencialesCambiadas", BindingFlags.Instance | BindingFlags.NonPublic)!.GetValue(ajustes);
                evento!.Invoke(ajustes, EventArgs.Empty);
                Exigir(Sesion.Usuario == null && ApiCliente.Token == null && Sesion.Solicitudes.Count == 0 && Sesion.Bloqueos.Count == 0, "Debe limpiar la sesión completa.");
                Exigir(contenido.Content is LoginView, "Debe volver a la pantalla de login.");
                Exigir(Control<BarraNavegacion>(principal, "BarraNavegacionPrincipal").Visibility == Visibility.Collapsed, "Debe ocultar la navegación.");
            }
            finally
            {
                // La ventana de prueba nunca se muestra; no se abre su confirmación de salida.
                principal.Closing -= (CancelEventHandler)Delegate.CreateDelegate(typeof(CancelEventHandler), principal, "MainWindow_Closing");
                principal.Close();
            }
        });
    }

    private static async Task Caso(string nombre, Func<Task> prueba)
    {
        Sesion.Cerrar();
        _api.Reiniciar();
        await prueba();
        Exigir(_api.Errores.IsEmpty, "Error en el servidor simulado.");
        _correctas++;
        Console.WriteLine("OK: " + nombre);
    }

    private static async Task EntrarAsync(bool admin = false)
    {
        _api.EsAdmin = admin;
        await Sesion.IniciarAsync(admin ? "admin_prueba" : "docente_prueba", "clave_ficticia");
    }

    private static CredencialesFormWindow PrepararCambioUsuario()
    {
        var ventana = new CredencialesFormWindow();
        Control<TextBox>(ventana, "UsuarioTextBox").Text = "  otro_docente  ";
        Control<PasswordBox>(ventana, "ActualPasswordBox").Password = "clave_actual";
        return ventana;
    }

    private static T Control<T>(FrameworkElement elemento, string nombre) where T : class =>
        (T)(elemento.FindName(nombre) ?? throw new Exception("No se encuentra el control: " + nombre));

    private static string Contenido(HomeView vista) => (string)Control<Button>(vista, "FicharBoton").Content;
    private static void Activar(HomeView vista) => vista.RaiseEvent(new RoutedEventArgs(FrameworkElement.LoadedEvent));
    private static void Desactivar(HomeView vista) => vista.RaiseEvent(new RoutedEventArgs(FrameworkElement.UnloadedEvent));
    private static void Pulsar(FrameworkElement vista, string nombre) => Control<Button>(vista, nombre).RaiseEvent(new RoutedEventArgs(Button.ClickEvent));
    private static void Exigir(bool condicion, string mensaje) { if (!condicion) throw new Exception(mensaje); }

    private static void Invocar(object objeto, string metodo, params object?[] argumentos) =>
        objeto.GetType().GetMethod(metodo, BindingFlags.Instance | BindingFlags.NonPublic)!.Invoke(objeto, argumentos);

    private static async Task Esperar(Func<bool> condicion, int limiteMilisegundos = 5000)
    {
        var inicio = DateTime.UtcNow;
        while (!condicion())
        {
            if ((DateTime.UtcNow - inicio).TotalMilliseconds > limiteMilisegundos) throw new TimeoutException("La comprobación no terminó a tiempo.");
            await Task.Delay(15);
        }
    }

    private static void Capturar(FrameworkElement vista, string nombre, int ancho, int alto)
    {
        vista.Measure(new Size(ancho, alto));
        vista.Arrange(new Rect(0, 0, ancho, alto));
        vista.UpdateLayout();
        var bitmap = new RenderTargetBitmap(ancho, alto, 96, 96, PixelFormats.Pbgra32);
        var fondo = new DrawingVisual();
        using (var dibujo = fondo.RenderOpen())
        {
            dibujo.DrawRectangle((Brush)Application.Current.FindResource("FondoClaroPincel"), null, new Rect(0, 0, ancho, alto));
        }
        bitmap.Render(fondo);
        bitmap.Render(vista);
        var png = new PngBitmapEncoder();
        png.Frames.Add(BitmapFrame.Create(bitmap));
        using var archivo = File.Create(Path.Combine(_capturas, nombre));
        png.Save(archivo);
    }
}
