using System.Net;
using System.Net.Sockets;
using System.Text;
using System.Text.Json;

namespace GimboAir.App.Services;

/// <summary>Antwortet im WLAN auf „GIMBO-AIR?“ des Handys mit Name, Port und Fingerabdruck.</summary>
public sealed class Discovery : IDisposable
{
    public const int Port = 47821;
    private static readonly byte[] Ask = Encoding.ASCII.GetBytes("GIMBO-AIR?");
    private UdpClient? _udp;
    private readonly CancellationTokenSource _cts = new();

    public Discovery(int tcpPort, string fingerprint)
    {
        var answer = Encoding.UTF8.GetBytes(JsonSerializer.Serialize(new { name = Environment.MachineName, port = tcpPort, fp = fingerprint }));
        _ = Task.Run(async () =>
        {
            while (!_cts.IsCancellationRequested)
            {
                try
                {
                    _udp ??= Open();
                    var r = await _udp.ReceiveAsync(_cts.Token);
                    if (r.Buffer.AsSpan().SequenceEqual(Ask)) await _udp.SendAsync(answer, r.RemoteEndPoint, _cts.Token);
                }
                catch (OperationCanceledException) { break; }
                catch (ObjectDisposedException) { break; }
                catch (SocketException) // Port belegt oder kurz nicht erreichbar: das Programm läuft trotzdem (gekoppelte Handys kennen die Adresse), gleich noch einmal
                {
                    if (_udp == null) await Task.Delay(TimeSpan.FromSeconds(10));
                }
            }
        });
    }

    private static UdpClient Open()
    {
        var udp = new UdpClient(AddressFamily.InterNetwork);
        try
        {
            udp.Client.SetSocketOption(SocketOptionLevel.Socket, SocketOptionName.ReuseAddress, true);
            udp.Client.Bind(new IPEndPoint(IPAddress.Any, Port));
            return udp;
        }
        catch
        {
            udp.Dispose();
            throw;
        }
    }

    public void Dispose()
    {
        _cts.Cancel();
        _udp?.Dispose();
    }
}
