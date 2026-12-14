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
    private readonly UdpClient _udp;
    private readonly CancellationTokenSource _cts = new();

    public Discovery(int tcpPort, string fingerprint)
    {
        _udp = new UdpClient(AddressFamily.InterNetwork);
        _udp.Client.SetSocketOption(SocketOptionLevel.Socket, SocketOptionName.ReuseAddress, true);
        _udp.Client.Bind(new IPEndPoint(IPAddress.Any, Port));
        var answer = Encoding.UTF8.GetBytes(JsonSerializer.Serialize(new { name = Environment.MachineName, port = tcpPort, fp = fingerprint }));
        _ = Task.Run(async () =>
        {
            while (!_cts.IsCancellationRequested)
            {
                try
                {
                    var r = await _udp.ReceiveAsync(_cts.Token);
                    if (r.Buffer.AsSpan().SequenceEqual(Ask)) await _udp.SendAsync(answer, r.RemoteEndPoint, _cts.Token);
                }
                catch (OperationCanceledException) { break; }
                catch (ObjectDisposedException) { break; }
                catch (SocketException) { } // z. B. Port kurz nicht erreichbar: weiter lauschen
            }
        });
    }

    public void Dispose()
    {
        _cts.Cancel();
        _udp.Dispose();
    }
}
