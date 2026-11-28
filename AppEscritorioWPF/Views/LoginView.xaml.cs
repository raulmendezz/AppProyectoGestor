using System.Windows;
using System.Windows.Controls;
using System.Windows.Input;

namespace AppEscritorioGestor;

public partial class LoginView : UserControl
{
    private bool _entrando;
    public event EventHandler? LoginCorrecto;

    public LoginView()
    {
        InitializeComponent();
        Loaded += (_, _) => UsuarioTextBox.Focus();
    }

    private void ContrasenaPasswordBox_KeyDown(object sender, KeyEventArgs e)
    {
        if (e.Key == Key.Enter)
        {
            e.Handled = true;
            EntrarBoton_Click(sender, e);
        }
    }

    private async void EntrarBoton_Click(object sender, RoutedEventArgs e)
    {
        if (_entrando) return;
        var usuario = UsuarioTextBox.Text.Trim();
        var contrasena = MostrarContrasenaCheckBox.IsChecked == true
            ? ContrasenaVisibleTextBox.Text : ContrasenaPasswordBox.Password;
        if (usuario.Length == 0 || contrasena.Length == 0)
        {
            MostrarError("Escribe tu usuario y tu contraseña.");
            return;
        }

        _entrando = true;
        EstablecerEntradasHabilitadas(false);
        EntrarBoton.Content = "Entrando...";
        ErrorTextBlock.Visibility = Visibility.Collapsed;
        try
        {
            await Sesion.IniciarAsync(usuario, contrasena);
            ContrasenaPasswordBox.Clear();
            ContrasenaVisibleTextBox.Clear();
            if (IsLoaded) LoginCorrecto?.Invoke(this, EventArgs.Empty);
        }
        catch (ApiException ex)
        {
            MostrarError(ex.Message);
        }
        finally
        {
            _entrando = false;
            EstablecerEntradasHabilitadas(true);
            EntrarBoton.Content = "Entrar";
        }
    }

    private void EstablecerEntradasHabilitadas(bool habilitadas)
    {
        UsuarioTextBox.IsEnabled = habilitadas;
        ContrasenaPasswordBox.IsEnabled = habilitadas;
        ContrasenaVisibleTextBox.IsEnabled = habilitadas;
        MostrarContrasenaCheckBox.IsEnabled = habilitadas;
        EntrarBoton.IsEnabled = habilitadas;
        ConfigurarServidorBoton.IsEnabled = habilitadas;
    }

    private void MostrarContrasenaCheckBox_Cambiado(object sender, RoutedEventArgs e)
    {
        var mostrar = MostrarContrasenaCheckBox.IsChecked == true;
        if (mostrar)
        {
            ContrasenaVisibleTextBox.Text = ContrasenaPasswordBox.Password;
            ContrasenaPasswordBox.Visibility = Visibility.Collapsed;
            ContrasenaVisibleTextBox.Visibility = Visibility.Visible;
            ContrasenaVisibleTextBox.Focus();
            ContrasenaVisibleTextBox.CaretIndex = ContrasenaVisibleTextBox.Text.Length;
        }
        else
        {
            ContrasenaPasswordBox.Password = ContrasenaVisibleTextBox.Text;
            ContrasenaVisibleTextBox.Clear();
            ContrasenaVisibleTextBox.Visibility = Visibility.Collapsed;
            ContrasenaPasswordBox.Visibility = Visibility.Visible;
            ContrasenaPasswordBox.Focus();
        }
    }

    private void ConfigurarServidorBoton_Click(object sender, RoutedEventArgs e)
    {
        if (_entrando) return;
        var ventana = new ServidorFormWindow { Owner = Window.GetWindow(this) };
        if (ventana.ShowDialog() == true)
        {
            ContrasenaPasswordBox.Clear();
            ContrasenaVisibleTextBox.Clear();
            ErrorTextBlock.Visibility = Visibility.Collapsed;
        }
    }

    private void MostrarError(string mensaje)
    {
        ErrorTextBlock.Text = mensaje;
        ErrorTextBlock.Visibility = Visibility.Visible;
    }
}
