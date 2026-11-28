using System.IO;
using System.Windows;

namespace AppEscritorioGestor;

public partial class ServidorFormWindow : Window
{
    public ServidorFormWindow(bool cerrarSesionAlGuardar = false)
    {
        InitializeComponent();
        ServidorTextBox.Text = ApiCliente.UrlBase;
        AvisoSesionTextBlock.Visibility = cerrarSesionAlGuardar ? Visibility.Visible : Visibility.Collapsed;
        GuardarBoton.Content = cerrarSesionAlGuardar ? "Guardar y cerrar sesión" : "Guardar";
        Loaded += (_, _) => ServidorTextBox.Focus();
    }

    private void GuardarBoton_Click(object sender, RoutedEventArgs e)
    {
        if (!ConfiguracionLocal.TryNormalizarServidor(ServidorTextBox.Text, out var servidor))
        {
            MostrarError("Introduce una URL válida, por ejemplo http://localhost:8080.");
            return;
        }
        if (servidor == ApiCliente.UrlBase)
        {
            DialogResult = false;
            return;
        }
        try
        {
            ApiCliente.CambiarServidor(servidor);
            DialogResult = true;
        }
        catch (Exception ex) when (ex is IOException or UnauthorizedAccessException)
        {
            MostrarError("No se pudo guardar la dirección. Comprueba los permisos e inténtalo de nuevo.");
        }
    }

    private void MostrarError(string mensaje)
    {
        ErrorTextBlock.Text = mensaje;
        ErrorTextBlock.Visibility = Visibility.Visible;
    }
}
