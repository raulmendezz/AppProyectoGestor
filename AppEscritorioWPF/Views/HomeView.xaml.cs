using System.Windows;
using System.Windows.Controls;
using System.Windows.Media;
using System.Windows.Threading;

namespace AppEscritorioGestor;

public partial class HomeView : UserControl
{
    public event EventHandler<string>? DestinoSolicitado;
    public event EventHandler? SalirSolicitado;
    private readonly DispatcherTimer _reloj = new() { Interval = TimeSpan.FromSeconds(1) };
    private Window? _ventana;
    private Fichaje? _fichajeActual;
    private bool _ocupado;
    private bool _estadoConocido;
    private bool _vistaActiva;
    private int _revision;

    public HomeView()
    {
        InitializeComponent();
        var usuario = Sesion.Usuario!;
        SaludoTextBlock.Text = $"Hola, {usuario.PrimerNombre}";
        AvatarBoton.Content = usuario.Iniciales;
        ActualizarReloj();
        _reloj.Tick += (_, _) => ActualizarReloj();
        Loaded += HomeView_Loaded;
        Unloaded += HomeView_Unloaded;
        if (Sesion.EsAdmin)
        {
            PermisosTituloTextBlock.Text = "Solicitudes";
            PermisosSubtituloTextBlock.Text = "Aprobar o rechazar";
            FichajeStackPanel.Visibility = Visibility.Collapsed;
            ActualizarFichajeBoton.Visibility = Visibility.Collapsed;
        }
    }

    private async void HomeView_Loaded(object sender, RoutedEventArgs e)
    {
        _vistaActiva = true;
        _revision++;
        _ocupado = false;
        _estadoConocido = false;
        _reloj.Start();
        _ventana = Window.GetWindow(this);
        if (_ventana != null) _ventana.Activated += Ventana_Activated;
        await CargarFichajeAsync();
    }

    private void HomeView_Unloaded(object sender, RoutedEventArgs e)
    {
        _vistaActiva = false;
        _revision++;
        _reloj.Stop();
        if (_ventana != null) _ventana.Activated -= Ventana_Activated;
        _ventana = null;
    }

    private void ActualizarReloj()
    {
        var ahora = DateTime.Now;
        HoraTextBlock.Text = ahora.ToString("HH:mm:ss");
        FechaTextBlock.Text = Utilidades.FechaLarga(ahora);
    }

    private async void Ventana_Activated(object? sender, EventArgs e)
    {
        ActualizarReloj();
        await CargarFichajeAsync();
    }

    private bool PeticionVigente(int revision, Usuario? usuario) =>
        _vistaActiva && revision == _revision && ReferenceEquals(usuario, Sesion.Usuario);

    private async Task CargarFichajeAsync()
    {
        if (!_vistaActiva || _ocupado || Sesion.Usuario?.Rol != RolUsuario.Profesor) return;
        var revision = _revision;
        var usuario = Sesion.Usuario;
        _ocupado = true;
        _estadoConocido = false;
        EstadoFichajeTextBlock.Text = "Consultando fichaje...";
        MensajeFichajeTextBlock.Visibility = Visibility.Collapsed;
        ActualizarBotonesFichaje();
        try
        {
            var fichaje = await ApiCliente.ObtenerFichajeActualAsync();
            if (!PeticionVigente(revision, usuario)) return;
            _fichajeActual = fichaje;
            _estadoConocido = true;
            ActualizarEstadoFichaje();
        }
        catch (ApiException ex)
        {
            if (!PeticionVigente(revision, usuario)) return;
            EstadoFichajeTextBlock.Text = "No se ha podido consultar el fichaje.";
            MostrarMensajeFichaje(ex.Message, error: true);
        }
        finally
        {
            if (PeticionVigente(revision, usuario))
            {
                _ocupado = false;
                ActualizarBotonesFichaje();
            }
        }
    }

    private async void ActualizarFichajeBoton_Click(object sender, RoutedEventArgs e)
    {
        await CargarFichajeAsync();
    }

    private async void FicharBoton_Click(object sender, RoutedEventArgs e)
    {
        if (!_vistaActiva || _ocupado || !_estadoConocido || Sesion.Usuario?.Rol != RolUsuario.Profesor) return;
        var revision = _revision;
        var usuario = Sesion.Usuario;
        var entrada = _fichajeActual == null;
        _ocupado = true;
        MensajeFichajeTextBlock.Visibility = Visibility.Collapsed;
        ActualizarBotonesFichaje();
        FicharBoton.Content = "Guardando...";
        try
        {
            var fichaje = entrada ? await ApiCliente.FicharAsync() : await ApiCliente.DesficharAsync();
            if (!PeticionVigente(revision, usuario)) return;
            _fichajeActual = entrada ? fichaje : null;
            ActualizarEstadoFichaje();
            MostrarMensajeFichaje(entrada ? "Entrada registrada." : "Salida registrada.", error: false);
        }
        catch (ApiException ex)
        {
            if (!PeticionVigente(revision, usuario)) return;
            // La respuesta puede perderse después de que la API haya guardado el cambio.
            // Hay que consultar el estado antes de permitir otro envío.
            _estadoConocido = false;
            EstadoFichajeTextBlock.Text = "Actualiza el fichaje para comprobar su estado.";
            MostrarMensajeFichaje(ex.Message, error: true);
        }
        finally
        {
            if (PeticionVigente(revision, usuario))
            {
                _ocupado = false;
                ActualizarBotonesFichaje();
            }
        }
    }

    private void ActualizarEstadoFichaje()
    {
        EstadoFichajeTextBlock.Text = _fichajeActual == null ? "Sin fichaje abierto."
            : $"Entrada: {_fichajeActual.Entrada.ToLocalTime():dd/MM/yyyy HH:mm}";
    }

    private void ActualizarBotonesFichaje()
    {
        ActualizarFichajeBoton.IsEnabled = !_ocupado;
        FicharBoton.IsEnabled = !_ocupado && _estadoConocido;
        FicharBoton.Content = _fichajeActual == null ? "Fichar" : "Desfichar";
    }

    private void MostrarMensajeFichaje(string mensaje, bool error)
    {
        MensajeFichajeTextBlock.Text = mensaje;
        MensajeFichajeTextBlock.Foreground = (Brush)FindResource(error ? "ErrorPincel" : "AzulPincel");
        MensajeFichajeTextBlock.Visibility = Visibility.Visible;
    }

    private void TarjetaBoton_Click(object sender, RoutedEventArgs e)
    {
        var destino = (string)((Button)sender).Tag;
        DestinoSolicitado?.Invoke(this, destino);
    }

    private void SalirBoton_Click(object sender, RoutedEventArgs e)
    {
        SalirSolicitado?.Invoke(this, EventArgs.Empty);
    }
}
