using System.Buffers;
using System.Net;
using System.Net.Security;
using System.Net.Sockets;
using System.Security.Cryptography.X509Certificates;
using System.Text;
using System.Text.Json;
using System.Text.Json.Nodes;

namespace GimboAir.App.Services;

/// <summary>
/// Der PC wartet, das Handy fragt: verschlüsselte Verbindung (TLS mit eigenem Zertifikat), je Anfrage eine Zeile JSON,
/// danach bei Bedarf die Bytes einer Datei. Befehle: pair, hello, rev, wait, list, get, put, del, unpair.
/// Ohne „hello“ mit gültigem Schlüssel gibt es außer „pair“ nichts.
/// </summary>
public sealed class Server : IDisposable
{
    public const int DefaultPort = 47820;
    private const int MaxLine = 1 << 20;

    private readonly X509Certificate2 _cert;
    private readonly string _fp;
    private readonly Func<string, string, Task<bool>> _askPair;
    private readonly CancellationTokenSource _cts = new();
    private readonly TcpListener _listener;
    private FileSystemWatcher? _watcher;

    public int Port { get; }

    /// <param name="askPair">Fragt am PC nach (Gerätename, Zahl), ob gekoppelt werden darf.</param>
    public Server(X509Certificate2 cert, Func<string, string, Task<bool>> askPair)
    {
        _cert = cert;
        _fp = Cert.Fingerprint(cert);
        _askPair = askPair;
        _listener = new TcpListener(IPAddress.Any, DefaultPort);
        try
        {
            _listener.Start();
        }
        catch (SocketException)
        {
            _listener = new TcpListener(IPAddress.Any, 0); // Port belegt: irgendeinen nehmen, das Handy erfährt ihn beim Finden
            _listener.Start();
        }
        Port = ((IPEndPoint)_listener.LocalEndpoint).Port;
        Watch();
        _ = Task.Run(AcceptLoop);
    }

    private static string Root => App.Settings.Folder;

    /// <summary>Jede Änderung im Ordner erhöht die Revision; eine wartende Anfrage des Handys („wait“) erfährt das sofort.</summary>
    public void Watch()
    {
        _watcher?.Dispose();
        _watcher = null;
        try
        {
            Directory.CreateDirectory(Root);
            _watcher = new FileSystemWatcher(Root)
            {
                IncludeSubdirectories = true,
                InternalBufferSize = 64 * 1024,
                NotifyFilter = NotifyFilters.FileName | NotifyFilters.DirectoryName | NotifyFilters.Size | NotifyFilters.LastWrite,
            };
            FileSystemEventHandler bump = (_, _) => Interlocked.Increment(ref Activity.Rev);
            _watcher.Changed += bump;
            _watcher.Created += bump;
            _watcher.Deleted += bump;
            _watcher.Renamed += (_, _) => Interlocked.Increment(ref Activity.Rev);
            _watcher.Error += (_, _) => Interlocked.Increment(ref Activity.Rev);
            _watcher.EnableRaisingEvents = true;
        }
        catch
        {
            // Ordner nicht erreichbar (z. B. Laufwerk fehlt): list meldet das dem Handy
        }
        Interlocked.Increment(ref Activity.Rev);
    }

    private async Task AcceptLoop()
    {
        while (!_cts.IsCancellationRequested)
        {
            TcpClient c;
            try
            {
                c = await _listener.AcceptTcpClientAsync(_cts.Token);
            }
            catch
            {
                break;
            }
            _ = Task.Run(async () =>
            {
                using (c)
                {
                    try
                    {
                        await Handle(c);
                    }
                    catch
                    {
                        // Verbindung abgebrochen oder Unsinn geschickt: nur diese Verbindung endet
                    }
                }
            });
        }
    }

    private async Task Handle(TcpClient client)
    {
        client.NoDelay = true;
        await using var ssl = new SslStream(client.GetStream(), false);
        using var auth = CancellationTokenSource.CreateLinkedTokenSource(_cts.Token);
        auth.CancelAfter(TimeSpan.FromSeconds(15));
        await ssl.AuthenticateAsServerAsync(new SslServerAuthenticationOptions { ServerCertificate = _cert }, auth.Token);
        var input = new BufferedStream(ssl, 64 * 1024);
        Device? dev = null;
        while (true)
        {
            var line = await ReadLine(input);
            if (line == null) return;
            var req = JsonNode.Parse(line)?.AsObject() ?? throw new InvalidDataException();
            var op = (string?)req["op"];
            if (op == "pair")
            {
                await Pair(ssl, req);
                continue;
            }
            if (op == "hello")
            {
                dev = App.Settings.FindDevice((string?)req["token"]);
                if (dev == null)
                {
                    await Reply(ssl, new { ok = false, error = "unpaired" });
                    return;
                }
                if (App.Settings.Paused)
                {
                    await Reply(ssl, new { ok = false, error = "paused" });
                    return;
                }
                lock (Settings.Lock) dev.LastSeen = DateTime.Now;
                Activity.Seen(dev.Name);
                await Reply(ssl, new { ok = true, name = Environment.MachineName, fid = App.Settings.FolderId, rev = Interlocked.Read(ref Activity.Rev), wait = true, now = true, cam = !SafePath.Overlap(Root, App.Settings.CameraFolder) });
                continue;
            }
            if (dev == null) return;
            switch (op)
            {
                case "rev":
                    Activity.Seen(dev.Name);
                    await Reply(ssl, new { rev = Interlocked.Read(ref Activity.Rev), paused = App.Settings.Paused });
                    break;
                case "wait":
                    Activity.Seen(dev.Name);
                    await Reply(ssl, new { rev = await WaitForChange((long?)req["rev"] ?? -1, (int?)req["max"] ?? 20), paused = App.Settings.Paused });
                    break;
                case "list":
                    await List(ssl);
                    break;
                case "get":
                    await Get(ssl, req);
                    break;
                case "put":
                    await Put(ssl, input, req);
                    break;
                case "del":
                    await Del(ssl, req);
                    break;
                case "unpair":
                    lock (Settings.Lock) App.Settings.Devices.Remove(dev);
                    App.Settings.Save();
                    await Reply(ssl, new { ok = true });
                    return;
                default:
                    return;
            }
        }
    }

    /// <summary>
    /// Bei offener App: antwortet, sobald sich im Ordner etwas getan hat und 0,5 s Ruhe ist (eine Kopie vieler Dateien = ein Abgleich),
    /// spätestens nach 20 s. So kommt eine Änderung am PC sofort am Handy an, ohne dass es dauernd fragt.
    /// </summary>
    /// <param name="max">Höchstens so viele Sekunden offen halten; neue Apps schicken 240 (seltener aufwachen schont den Akku), alte nichts.</param>
    private async Task<long> WaitForChange(long since, int max)
    {
        var until = DateTime.UtcNow.AddSeconds(Math.Clamp(max, 1, 300));
        long rev;
        while ((rev = Interlocked.Read(ref Activity.Rev)) == since && DateTime.UtcNow < until) await Task.Delay(100, _cts.Token);
        if (rev == since) return rev;
        for (var quiet = 0; quiet < 4 && DateTime.UtcNow < until.AddSeconds(5);)
        {
            await Task.Delay(125, _cts.Token);
            var now = Interlocked.Read(ref Activity.Rev);
            quiet = now == rev ? quiet + 1 : 0;
            rev = now;
        }
        return rev;
    }

    private async Task Pair(Stream s, JsonObject req)
    {
        var name = ((string?)req["name"] ?? "Handy").Trim();
        if (name.Length > 60) name = name[..60];
        var token = (string?)req["token"];
        if (token is not { Length: >= 32 and <= 200 })
        {
            await Reply(s, new { ok = false, error = "token" });
            return;
        }
        var ok = await _askPair(name, Cert.PairCode(_fp, token));
        if (ok)
        {
            lock (Settings.Lock)
            {
                App.Settings.Devices.Add(new Device { Name = name, TokenHash = Settings.Hash(token), Paired = DateTime.Now });
            }
            App.Settings.Save();
        }
        await Reply(s, ok ? new { ok = true, name = Environment.MachineName } : (object)new { ok = false, error = "denied" });
    }

    private static async Task List(Stream s)
    {
        if (!Directory.Exists(Root))
        {
            await Reply(s, new { ok = false, error = "nofolder" }); // nie eine leere Liste melden, sonst löscht das Handy alles
            return;
        }
        var files = new List<object>();
        var opt = new EnumerationOptions { RecurseSubdirectories = true, IgnoreInaccessible = true };
        foreach (var f in new DirectoryInfo(Root).EnumerateFiles("*", opt))
        {
            var rel = SafePath.Relative(Root, f.FullName);
            if (rel.Split('/').Any(SafePath.Ignored)) continue;
            files.Add(new { p = rel, s = f.Length, m = new DateTimeOffset(f.LastWriteTimeUtc).ToUnixTimeMilliseconds() });
        }
        await Reply(s, new { ok = true, files });
    }

    private static async Task Get(Stream s, JsonObject req)
    {
        var full = SafePath.Resolve(Root, (string?)req["p"]);
        FileStream fs;
        try
        {
            if (full == null) throw new FileNotFoundException();
            fs = new FileStream(full, FileMode.Open, FileAccess.Read, FileShare.ReadWrite | FileShare.Delete, 1 << 16, FileOptions.SequentialScan);
        }
        catch
        {
            await Reply(s, new { ok = false, error = "missing" });
            return;
        }
        await using (fs)
        {
            var size = fs.Length;
            var offset = Math.Clamp((long?)req["o"] ?? 0, 0, size);
            var m = new DateTimeOffset(File.GetLastWriteTimeUtc(full!)).ToUnixTimeMilliseconds();
            await Reply(s, new { ok = true, s = size, m });
            fs.Position = offset;
            var t = Activity.Add(Path.GetFileName(full!), Direction.ToPhone, size, offset);
            await Copy(fs, s, size - offset, t); // wird die Datei währenddessen kürzer, bricht die Verbindung ab und das Handy versucht es neu
            await s.FlushAsync();
        }
    }

    /// <summary>Halbe Übertragungen, die nie fortgesetzt wurden (Datei am Handy inzwischen geändert oder gelöscht), nach 7 Tagen weg; wie am Handy.</summary>
    public static void CleanParts(params string[] roots)
    {
        var old = DateTime.UtcNow.AddDays(-7);
        // AttributesToSkip = 0: große halbe Dateien sind versteckt
        var opt = new EnumerationOptions { RecurseSubdirectories = true, IgnoreInaccessible = true, AttributesToSkip = 0 };
        foreach (var root in roots)
            try
            {
                if (!Directory.Exists(root)) continue;
                foreach (var f in Directory.EnumerateFiles(root, $"{SafePath.Own}-part-*", opt))
                    try
                    {
                        if (File.GetLastWriteTimeUtc(f) < old) File.Delete(f);
                    }
                    catch (Exception e) when (e is IOException or UnauthorizedAccessException) { } // gerade in Arbeit: nächstes Mal
            }
            catch (Exception e) when (e is IOException or UnauthorizedAccessException) { } // Laufwerk weg: nächstes Mal
    }

    /// <summary>Wirft, wenn das Aufräumen Falsches löscht oder versteckte alte Reste übersieht (läuft mit --selfcheck).</summary>
    public static void SelfCheck()
    {
        var root = Path.Combine(Path.GetTempPath(), "gimbo-selfcheck-" + Guid.NewGuid().ToString("N"));
        try
        {
            var sub = Directory.CreateDirectory(Path.Combine(root, "a")).FullName;
            string Make(string name, int days, bool hidden = false)
            {
                var f = Path.Combine(sub, name);
                File.WriteAllText(f, "x");
                File.SetLastWriteTimeUtc(f, DateTime.UtcNow.AddDays(-days));
                if (hidden) File.SetAttributes(f, FileAttributes.Hidden);
                return f;
            }
            var stale = Make($"{SafePath.Own}-part-5-0-alt.mp4", 8, hidden: true);
            var fresh = Make($"{SafePath.Own}-part-5-0-neu.mp4", 1);
            var normal = Make("alt.mp4", 30);
            CleanParts(root);
            if (File.Exists(stale) || !File.Exists(fresh) || !File.Exists(normal)) throw new InvalidOperationException("CleanParts: löscht das Falsche");
        }
        finally
        {
            if (Directory.Exists(root)) Directory.Delete(root, true);
        }
    }

    private static async Task Put(Stream s, Stream input, JsonObject req)
    {
        // „to: cam“ = Kamera-Upload: eigener Ordner außerhalb des Air-Ordners, das Handy listet ihn nie
        var cam = (string?)req["to"] == "cam";
        var root = cam ? App.Settings.CameraFolder : Root;
        // Air-Ordner inzwischen so umgestellt, dass er den Kamera-Ordner enthält: sonst gingen die Fotos zurück aufs Handy
        var full = cam && SafePath.Overlap(Root, root) ? null : SafePath.Resolve(root, (string?)req["p"]);
        var size = (long?)req["s"] ?? -1;
        var m = (long?)req["m"] ?? 0;
        var now = (bool?)req["now"] == true; // kleine Datei: Inhalt folgt sofort und ganz, ohne dass wir den Stand melden
        if (full == null || size < 0)
        {
            if (now) await Skip(input, size); // Inhalt ist schon unterwegs: überlesen, damit die Verbindung weiter passt
            await Reply(s, new { ok = false, error = "path" });
            return;
        }
        var dir = Path.GetDirectoryName(full)!;
        Directory.CreateDirectory(dir);
        // Halbe Übertragung: Größe, Zeit und Name stecken im Namen (als kurzer Hash wie am Handy, lange Namen kämen sonst über 255 Zeichen),
        // so wird nur dieselbe Fassung fortgesetzt
        var key = System.Security.Cryptography.SHA256.HashData(System.Text.Encoding.UTF8.GetBytes($"{size}|{m}|{Path.GetFileName(full)}"));
        var part = Path.Combine(dir, $"{SafePath.Own}-part-{Convert.ToHexString(key)[..24]}");
        // Möglichst wenige Dateisystem-Aufrufe je Datei (jeder kostet, mit Virenscanner erst recht): bei vielen kleinen Dateien zählt das
        var big = size >= 1 << 20;
        FileStream fs;
        try
        {
            fs = new FileStream(part, FileMode.OpenOrCreate, FileAccess.Write, FileShare.None, 1 << 16);
        }
        catch (Exception e) when (e is IOException or UnauthorizedAccessException) // z. B. Name zu lang: nur diese Datei auslassen
        {
            if (now) await Skip(input, size);
            await Reply(s, new { ok = false, error = "busy" });
            return;
        }
        Transfer t;
        await using (fs)
        {
            var have = now ? 0 : Math.Min(fs.Length, size);
            if (!now) await Reply(s, new { ok = true, o = have });
            if (big) File.SetAttributes(part, FileAttributes.Hidden); // dauert länger: im Explorer unsichtbar, bis sie fertig ist
            fs.SetLength(have);
            fs.Position = have;
            await Copy(input, fs, size - have, t = Activity.Add(Path.GetFileName(full), Direction.FromPhone, size, have));
            await fs.FlushAsync();
            File.SetLastWriteTimeUtc(fs.SafeFileHandle, m > 0 ? DateTimeOffset.FromUnixTimeMilliseconds(m).UtcDateTime : DateTime.UtcNow);
        }
        var known = false;
        try
        {
            if (big) File.SetAttributes(part, FileAttributes.Normal);
            // Kamera-Foto noch einmal geschickt (Handy neu eingerichtet): gleiche Datei nicht in den Papierkorb, nur verwerfen
            known = cam && File.Exists(full) && new FileInfo(full).Length == size && Math.Abs((File.GetLastWriteTimeUtc(full) - File.GetLastWriteTimeUtc(part)).TotalSeconds) < 2;
            if (known) File.Delete(part);
            else
            {
                if (File.Exists(full) && !Recycle.File(root, full)) throw new IOException(); // alte Fassung nie endgültig löschen: lieber später noch einmal
                File.Move(part, full, true);
            }
        }
        catch (Exception e) when (e is IOException or UnauthorizedAccessException) // z. B. in Excel offen: später noch einmal, der Rest läuft weiter
        {
            Activity.Remove(t); // nicht angekommen: nicht als fertig im Verlauf und im Fortschritt zählen
            Interlocked.Decrement(ref Activity.Finished);
            await Reply(s, new { ok = false, error = "busy" });
            return;
        }
        if (!known) App.Me.Arrived(full); // schon da gewesen: keine Meldung
        // Zeit, wie sie wirklich gespeichert ist (exFAT/FAT runden): sonst sähe das Handy die Datei beim nächsten Mal als geändert
        await Reply(s, new { ok = true, m = new DateTimeOffset(File.GetLastWriteTimeUtc(full)).ToUnixTimeMilliseconds() });
    }

    private static async Task Del(Stream s, JsonObject req)
    {
        var full = SafePath.Resolve(Root, (string?)req["p"]);
        if (full != null && File.Exists(full))
        {
            Activity.Add(Path.GetFileName(full), Direction.Deleted, 0);
            if (!Recycle.File(Root, full))
            {
                await Reply(s, new { ok = false, error = "busy" });
                return;
            }
            Recycle.EmptyParents(Root, full);
        }
        await Reply(s, new { ok = true });
    }

    private static async Task Skip(Stream from, long count)
    {
        if (count is < 0 or > 1 << 20) throw new IOException("put"); // so viel schickt das Handy nie ohne Rückfrage: Verbindung beenden
        var buf = new byte[(int)count];
        await from.ReadExactlyAsync(buf);
    }

    private static async Task Copy(Stream from, Stream to, long count, Transfer t)
    {
        var buf = ArrayPool<byte>.Shared.Rent(256 * 1024);
        try
        {
            while (count > 0)
            {
                var n = await from.ReadAsync(buf.AsMemory(0, (int)Math.Min(buf.Length, count)));
                if (n == 0) throw new EndOfStreamException();
                await to.WriteAsync(buf.AsMemory(0, n));
                count -= n;
                Interlocked.Add(ref t.Done, n);
            }
        }
        finally
        {
            if (t.Done >= t.Total) Interlocked.Increment(ref Activity.Finished);
            t.Ended = true; // auch bei Abbruch: sonst bliebe der Fortschritt ewig stehen
            ArrayPool<byte>.Shared.Return(buf);
        }
    }

    private static async Task Reply(Stream s, object o)
    {
        var bytes = JsonSerializer.SerializeToUtf8Bytes(o);
        await s.WriteAsync(bytes);
        await s.WriteAsync("\n"u8.ToArray());
        await s.FlushAsync();
    }

    private static async Task<string?> ReadLine(Stream s)
    {
        var buf = new MemoryStream();
        var one = new byte[1];
        while (true)
        {
            if (await s.ReadAsync(one) == 0) return buf.Length == 0 ? null : throw new EndOfStreamException();
            if (one[0] == (byte)'\n') return Encoding.UTF8.GetString(buf.GetBuffer(), 0, (int)buf.Length);
            if (buf.Length >= MaxLine) throw new InvalidDataException("Zeile zu lang");
            buf.WriteByte(one[0]);
        }
    }

    public void Dispose()
    {
        _cts.Cancel();
        _listener.Stop();
        _watcher?.Dispose();
    }
}
