using System.Text.Json;

namespace AppEscritorioGestor;

public class Fichaje
{
    public long Id { get; set; }
    public DateTimeOffset Entrada { get; set; }
    public DateTimeOffset? Salida { get; set; }

    public static Fichaje DesdeJson(JsonElement json)
    {
        return new Fichaje
        {
            Id = json.GetProperty("idFichaje").GetInt64(),
            Entrada = json.GetProperty("entrada").GetDateTimeOffset(),
            Salida = json.TryGetProperty("salida", out var salida) && salida.ValueKind != JsonValueKind.Null
                ? salida.GetDateTimeOffset() : null
        };
    }
}
