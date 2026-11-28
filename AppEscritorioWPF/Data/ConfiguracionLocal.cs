using System.IO;
using System.Text.Json;

namespace AppEscritorioGestor;

public static class ConfiguracionLocal
{
    private static readonly string Ruta = Path.Combine(
        Environment.GetEnvironmentVariable("LOCALAPPDATA")
            ?? Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData),
        "AppEscritorioGestor", "ajustes.json");

    public static string CargarServidor()
    {
        try
        {
            if (File.Exists(Ruta))
            {
                using var documento = JsonDocument.Parse(File.ReadAllText(Ruta));
                if (documento.RootElement.ValueKind == JsonValueKind.Object
                    && documento.RootElement.TryGetProperty("servidor", out var valor)
                    && valor.ValueKind == JsonValueKind.String
                    && TryNormalizarServidor(valor.GetString(), out var servidor))
                {
                    return servidor;
                }
            }
        }
        catch (Exception ex) when (ex is IOException or UnauthorizedAccessException or JsonException)
        {
            // Una preferencia ausente o dañada no debe impedir abrir la aplicación.
        }
        return "http://localhost:8080";
    }

    public static bool TryNormalizarServidor(string? valor, out string servidor)
    {
        servidor = "";
        if (!Uri.TryCreate(valor?.Trim(), UriKind.Absolute, out var uri)
            || (uri.Scheme != Uri.UriSchemeHttp && uri.Scheme != Uri.UriSchemeHttps)
            || string.IsNullOrWhiteSpace(uri.Host)
            || uri.UserInfo.Length > 0 || uri.Query.Length > 0 || uri.Fragment.Length > 0)
        {
            return false;
        }
        servidor = uri.AbsoluteUri.TrimEnd('/');
        return true;
    }

    public static void GuardarServidor(string servidor)
    {
        if (!TryNormalizarServidor(servidor, out var normalizado))
        {
            throw new ArgumentException("Introduce una URL válida, por ejemplo http://localhost:8080.");
        }
        Directory.CreateDirectory(Path.GetDirectoryName(Ruta)!);
        File.WriteAllText(Ruta, JsonSerializer.Serialize(new { servidor = normalizado }));
    }
}
