using System.ComponentModel;
using System.Text;
using System.Windows;
using System.Windows.Controls;

namespace AppEscritorioGestor;

public partial class CredencialesFormWindow : Window
{
    private readonly string _usuarioOriginal;
    private bool _guardando;
    public bool CredencialesGuardadas { get; private set; }

    public CredencialesFormWindow()
    {
        InitializeComponent();
        _usuarioOriginal = Sesion.Usuario!.Username;
        UsuarioTextBox.Text = _usuarioOriginal;
        Loaded += (_, _) => ActualPasswordBox.Focus();
    }

    private async void GuardarBoton_Click(object sender, RoutedEventArgs e)
    {
        if (_guardando) return;
        var usuario = UsuarioTextBox.Text.Trim();
        var mostrar = MostrarContrasenasCheckBox.IsChecked == true;
        var actual = mostrar ? ActualVisibleTextBox.Text : ActualPasswordBox.Password;
        var nueva = mostrar ? NuevaVisibleTextBox.Text : NuevaPasswordBox.Password;
        var confirmacion = mostrar ? ConfirmacionVisibleTextBox.Text : ConfirmacionPasswordBox.Password;
        if (string.IsNullOrWhiteSpace(usuario) || usuario.Length > 50)
        {
            MostrarError("El nombre de usuario debe tener entre 1 y 50 caracteres.");
            return;
        }
        if (string.IsNullOrWhiteSpace(actual))
        {
            MostrarError("Introduce tu contraseña actual.");
            return;
        }
        if (nueva.Length > 0 && (string.IsNullOrWhiteSpace(nueva) || Encoding.UTF8.GetByteCount(nueva) > 72))
        {
            MostrarError("La nueva contraseña no puede contener solo espacios ni superar 72 bytes en UTF-8.");
            return;
        }
        if (nueva != confirmacion)
        {
            MostrarError("Las contraseñas nuevas no coinciden.");
            return;
        }
        if (usuario == _usuarioOriginal && nueva.Length == 0)
        {
            MostrarError("Cambia el usuario o escribe una nueva contraseña.");
            return;
        }

        _guardando = true;
        FormularioStackPanel.IsEnabled = false;
        GuardarBoton.IsEnabled = false;
        CancelarBoton.IsEnabled = false;
        GuardarBoton.Content = "Guardando...";
        ErrorTextBlock.Visibility = Visibility.Collapsed;
        try
        {
            await ApiCliente.CambiarCredencialesAsync(actual,
                usuario == _usuarioOriginal ? null : usuario, nueva.Length == 0 ? null : nueva);
            CredencialesGuardadas = true;
            _guardando = false;
            Close();
        }
        catch (ApiException ex)
        {
            ActualPasswordBox.Clear();
            ActualVisibleTextBox.Clear();
            MostrarError(ex.Message);
        }
        finally
        {
            _guardando = false;
            if (!CredencialesGuardadas)
            {
                FormularioStackPanel.IsEnabled = true;
                GuardarBoton.IsEnabled = true;
                CancelarBoton.IsEnabled = true;
                GuardarBoton.Content = "Guardar cambios";
            }
        }
    }

    private void MostrarContrasenasCheckBox_Cambiado(object sender, RoutedEventArgs e)
    {
        var mostrar = MostrarContrasenasCheckBox.IsChecked == true;
        CambiarVisibilidad(ActualPasswordBox, ActualVisibleTextBox, mostrar);
        CambiarVisibilidad(NuevaPasswordBox, NuevaVisibleTextBox, mostrar);
        CambiarVisibilidad(ConfirmacionPasswordBox, ConfirmacionVisibleTextBox, mostrar);
    }

    private static void CambiarVisibilidad(PasswordBox oculto, TextBox visible, bool mostrar)
    {
        if (mostrar)
        {
            visible.Text = oculto.Password;
        }
        else
        {
            oculto.Password = visible.Text;
            visible.Clear();
        }
        oculto.Visibility = mostrar ? Visibility.Collapsed : Visibility.Visible;
        visible.Visibility = mostrar ? Visibility.Visible : Visibility.Collapsed;
    }

    private void MostrarError(string mensaje)
    {
        ErrorTextBlock.Text = mensaje;
        ErrorTextBlock.Visibility = Visibility.Visible;
    }

    private void CredencialesFormWindow_Closing(object? sender, CancelEventArgs e)
    {
        if (_guardando) e.Cancel = true;
    }

    private void CredencialesFormWindow_Closed(object? sender, EventArgs e)
    {
        ActualPasswordBox.Clear();
        NuevaPasswordBox.Clear();
        ConfirmacionPasswordBox.Clear();
        ActualVisibleTextBox.Clear();
        NuevaVisibleTextBox.Clear();
        ConfirmacionVisibleTextBox.Clear();
    }
}
