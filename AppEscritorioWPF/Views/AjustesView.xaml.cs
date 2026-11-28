using System.Windows;
using System.Windows.Controls;

namespace AppEscritorioGestor;

public partial class AjustesView : UserControl
{
    public event EventHandler? VolverInicioSolicitado;
    public event EventHandler? ServidorCambiado;

    public AjustesView()
    {
        InitializeComponent();
        ServidorTextBlock.Text = ApiCliente.UrlBase;
    }

    private void CambiarServidorBoton_Click(object sender, RoutedEventArgs e)
    {
        var ventana = new ServidorFormWindow(cerrarSesionAlGuardar: true) { Owner = Window.GetWindow(this) };
        if (ventana.ShowDialog() == true)
        {
            ServidorCambiado?.Invoke(this, EventArgs.Empty);
        }
    }

    private void VolverInicioBoton_Click(object sender, RoutedEventArgs e)
    {
        VolverInicioSolicitado?.Invoke(this, EventArgs.Empty);
    }
}
