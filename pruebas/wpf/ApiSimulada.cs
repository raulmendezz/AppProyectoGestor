using System.Collections.Concurrent;
using System.IO;
using System.Net;
using System.Net.Sockets;
using System.Text;
using System.Text.Json;

namespace PruebasWpf;

internal record Peticion(string Metodo, string Ruta, string Cuerpo, Dictionary<string, string> Cabeceras);
internal record Respuesta(int Codigo, string Cuerpo)
{
    public static Respuesta Json(int codigo, object cuerpo) => new(codigo, JsonSerializer.Serialize(cuerpo));
}

// Servidor de pruebas en un puerto local aleatorio. No reenvía peticiones a ninguna API.
internal sealed class ApiSimulada : IDisposable
{
    private readonly TcpListener _listener = new(IPAddress.Loopback, 0);
    private readonly CancellationTokenSource _cancelacion = new();
    public ConcurrentQueue<Peticion> Peticiones { get; } = new();
    public ConcurrentQueue<Exception> Errores { get; } = new();
    public volatile bool EsAdmin;
    public volatile bool Fichado;
    public Func<Peticion, Task<Respuesta>>? Responder;
    public string Url { get; }

    public ApiSimulada()
    {
        _listener.Start();
        Url = $"http://localhost:{((IPEndPoint)_listener.LocalEndpoint).Port}";
        _ = EscucharAsync();
    }

    public void Reiniciar()
    {
        Responder = null;
        EsAdmin = false;
        Fichado = false;
        Peticiones.Clear();
    }

    public static object Registro(bool cerrado = false) => new
    {
        idFichaje = 4294967300L,
        entrada = "2026-12-04T08:00:00.123456789Z",
        salida = cerrado ? "2026-12-04T15:00:00Z" : null
    };

    private async Task EscucharAsync()
    {
        try
        {
            while (!_cancelacion.IsCancellationRequested)
            {
                var cliente = await _listener.AcceptTcpClientAsync(_cancelacion.Token);
                _ = AtenderAsync(cliente);
            }
        }
        catch (OperationCanceledException) { }
        catch (SocketException) when (_cancelacion.IsCancellationRequested) { }
    }

    private async Task AtenderAsync(TcpClient cliente)
    {
        using (cliente)
        {
            try
            {
                var stream = cliente.GetStream();
                var bytesCabecera = new List<byte>();
                var byteLeido = new byte[1];
                while (true)
                {
                    if (await stream.ReadAsync(byteLeido, _cancelacion.Token) == 0) return;
                    bytesCabecera.Add(byteLeido[0]);
                    if (bytesCabecera.Count >= 4 && bytesCabecera.TakeLast(4).SequenceEqual(new byte[] { 13, 10, 13, 10 })) break;
                    if (bytesCabecera.Count > 16384) throw new InvalidOperationException("Cabecera de prueba demasiado grande.");
                }
                var lineas = Encoding.ASCII.GetString(bytesCabecera.ToArray()).Split("\r\n");
                var inicio = lineas[0].Split(' ');
                var cabeceras = new Dictionary<string, string>(StringComparer.OrdinalIgnoreCase);
                foreach (var linea in lineas.Skip(1).Where(l => l.Contains(':')))
                {
                    int separador = linea.IndexOf(':');
                    cabeceras[linea[..separador]] = linea[(separador + 1)..].Trim();
                }
                int longitud = cabeceras.TryGetValue("Content-Length", out var contenido) ? int.Parse(contenido) : 0;
                var cuerpo = new byte[longitud];
                await stream.ReadExactlyAsync(cuerpo, _cancelacion.Token);
                var peticion = new Peticion(inicio[0], inicio[1], Encoding.UTF8.GetString(cuerpo), cabeceras);
                Peticiones.Enqueue(peticion);
                var responder = Responder;
                var respuesta = responder == null ? RespuestaPredeterminada(peticion) : await responder(peticion);
                var datos = Encoding.UTF8.GetBytes(respuesta.Cuerpo);
                var cabecera = Encoding.ASCII.GetBytes($"HTTP/1.1 {respuesta.Codigo} Prueba\r\nContent-Type: application/json; charset=utf-8\r\nContent-Length: {datos.Length}\r\nConnection: close\r\n\r\n");
                await stream.WriteAsync(cabecera, _cancelacion.Token);
                await stream.WriteAsync(datos, _cancelacion.Token);
            }
            catch (OperationCanceledException) when (_cancelacion.IsCancellationRequested) { }
            catch (Exception ex)
            {
                Errores.Enqueue(ex);
            }
        }
    }

    public Respuesta RespuestaPredeterminada(Peticion peticion)
    {
        switch (peticion.Metodo + " " + peticion.Ruta)
        {
            case "POST /api/auth/login":
                return Respuesta.Json(200, new { token = "token-ficticio-wpf", tipo = "Bearer", expiraEnSegundos = 3600 });
            case "GET /api/auth/me":
                return Respuesta.Json(200, new
                {
                    username = EsAdmin ? "admin_prueba" : "docente_prueba",
                    rol = EsAdmin ? "ADMIN" : "PROFESOR",
                    profesor = EsAdmin ? null : new
                    {
                        idProfesor = 12, nombre = "Profesor", apellidos = "Prueba WPF",
                        departamento = "Departamento ficticio", especialidad = "Prueba", telefono = "000000000"
                    }
                });
            case "GET /api/fichajes/actual":
                return Respuesta.Json(200, new { fichado = Fichado, fichaje = Fichado ? Registro() : null });
            case "POST /api/fichajes/entrada":
                Fichado = true;
                return Respuesta.Json(201, Registro());
            case "POST /api/fichajes/salida":
                Fichado = false;
                return Respuesta.Json(200, Registro(cerrado: true));
            case "PUT /api/auth/credenciales":
                return new Respuesta(204, "");
            default:
                throw new InvalidOperationException("Petición no prevista en las pruebas: " + peticion.Metodo + " " + peticion.Ruta);
        }
    }

    public void Dispose()
    {
        _cancelacion.Cancel();
        _listener.Stop();
        _cancelacion.Dispose();
    }
}
