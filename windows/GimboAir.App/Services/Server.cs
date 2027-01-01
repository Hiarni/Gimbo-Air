using System.Buffers;
using System.Buffers.Binary;
using System.Collections.Concurrent;
using System.Net;
using System.Net.Security;
using System.Net.Sockets;
using System.Security.Cryptography.X509Certificates;
using System.Text;
using System.Text.Json;
using System.Text.Json.Nodes;
using System.Text.RegularExpressions;

namespace GimboAir.App.Services;

/// <summary>TLS mit eigenem Zertifikat, je Anfrage eine Zeile JSON, danach bei Bedarf die Bytes einer Datei; ohne „hello“ mit gültigem Schlüssel gibt es außer „pair“ nichts.
/// Große Dateien gehen in Stücken („f“), wenn beide Seiten das können: je Stück 4 Byte Länge, 0 = fertig, -1 = abgebrochen (Datei inzwischen geändert, verschoben oder gelöscht), -2 = Lesefehler beim Sender.</summary>
public sealed class Server : IDisposable
{
    public const int DefaultPort = 47820;
    private const int MaxLine = 1 << 20;

    private readonly X509Certificate2 _cert;
    private readonly string _fp;
    private readonly Func<string, string, CancellationToken, Task<bool>> _askPair;
    private readonly CancellationTokenSource _cts = new();
    private readonly TcpListener _listener;
    private FileSystemWatcher? _watcher;

    public int Port { get; }

    /// <param name="askPair">Fragt am PC nach (Gerätename, Zahl), ob gekoppelt werden darf; das Signal schließt die Frage, wenn das Handy weg ist.</param>
    public Server(X509Certificate2 cert, Func<string, string, CancellationToken, Task<bool>> askPair)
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
        _ = Task.Run(AcceptLoop);
        _ = Task.Run(Watch); // liegt der Ordner auf einem ausgeschalteten NAS, wartet Windows hier lange: der Start und das Handy nicht
    }

    private static string Root => App.Settings.Folder;

    /// <summary>Jede Änderung im Ordner erhöht die Revision; eine wartende Anfrage des Handys („wait“) erfährt das sofort.</summary>
    public void Watch()
    {
        lock (_watchLock) StartWatch();
        Interlocked.Increment(ref Activity.Rev);
    }

    /// <summary>USB-Stick oder Netzlaufwerk war weg und ist wieder da: Windows beobachtet dann nicht von selbst weiter.</summary>
    private void Heal()
    {
        // Auch ein umbenannter Ordner gilt dem Beobachter als gesund: hat die Liste ihn als fehlend gemeldet, zählt sein Wiederkommen als Änderung
        if (!_missing && _watcher is { EnableRaisingEvents: true } || !Directory.Exists(Root)) return;
        lock (_watchLock)
        {
            if (!_missing && _watcher is { EnableRaisingEvents: true } || !StartWatch()) return;
            _missing = false;
        }
        Interlocked.Increment(ref Activity.Rev);
    }

    private volatile bool _missing;

    private readonly Lock _watchLock = new();

    private bool StartWatch()
    {
        _watcher?.Dispose();
        _watcher = null;
        try
        {
            // Fehlenden Ordner nicht anlegen: leer angelegt sähe er für das Handy aus wie „alles gelöscht“
            _watcher = new FileSystemWatcher(Root)
            {
                IncludeSubdirectories = true,
                InternalBufferSize = 64 * 1024,
                NotifyFilter = NotifyFilters.FileName | NotifyFilters.DirectoryName | NotifyFilters.Size | NotifyFilters.LastWrite,
            };
            // Eigene Hilfsdateien zählen nicht, sonst weckt ein scheiterndes Hochladen das Handy endlos; fertige Dateien kommen als Umbenennen mit echtem Namen
            static bool Own(string? name) => (name ?? "").Split('\\', '/').Any(d => d.StartsWith(SafePath.Own, StringComparison.OrdinalIgnoreCase));
            FileSystemEventHandler bump = (_, e) =>
            {
                if (Own(e.Name)) return;
                // Ordner „geändert“ heißt nur: darin kam etwas dazu oder weg (auch eine eigene Teildatei). Die Dateien melden sich selbst
                if (e.ChangeType == WatcherChangeTypes.Changed && Directory.Exists(e.FullPath)) return;
                Interlocked.Increment(ref Activity.Rev);
            };
            _watcher.Changed += bump;
            _watcher.Created += bump;
            _watcher.Deleted += bump;
            _watcher.Renamed += (_, e) => { if (!Own(e.Name) || !Own(e.OldName)) Interlocked.Increment(ref Activity.Rev); };
            _watcher.Error += (_, _) => Interlocked.Increment(ref Activity.Rev);
            _watcher.EnableRaisingEvents = true;
            return true;
        }
        catch
        {
            _watcher?.Dispose();
            _watcher = null;
            return false; // Ordner nicht erreichbar (z. B. Laufwerk fehlt): list meldet das dem Handy
        }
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
            catch (SocketException) when (!_cts.IsCancellationRequested) // Gegenstelle schon wieder weg o. Ä.: nur diese Verbindung, weiter annehmen
            {
                await Task.Delay(100);
                continue;
            }
            catch
            {
                break; // Programm endet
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

    private static void KeepAlive(TcpClient client, int time, int interval, int retries)
    {
        client.Client.SetSocketOption(SocketOptionLevel.Tcp, SocketOptionName.TcpKeepAliveTime, time);
        client.Client.SetSocketOption(SocketOptionLevel.Tcp, SocketOptionName.TcpKeepAliveInterval, interval);
        client.Client.SetSocketOption(SocketOptionLevel.Tcp, SocketOptionName.TcpKeepAliveRetryCount, retries);
    }

    private async Task Handle(TcpClient client)
    {
        client.NoDelay = true;
        // Handy ohne Abmeldung weg (WLAN aus, während die Warte-Anfrage ruht): nach gut 2 min merken statt die Verbindung ewig zu halten
        try
        {
            client.Client.SetSocketOption(SocketOptionLevel.Socket, SocketOptionName.KeepAlive, true);
            KeepAlive(client, 60, 10, 6);
        }
        catch (SocketException) { } // Windows 10 vor 1709 kennt die Zeiten nicht: dann eben mit den Standardwerten
        await using var ssl = new SslStream(client.GetStream(), false);
        using var auth = CancellationTokenSource.CreateLinkedTokenSource(_cts.Token);
        auth.CancelAfter(TimeSpan.FromSeconds(15));
        await ssl.AuthenticateAsServerAsync(new SslServerAuthenticationOptions { ServerCertificate = _cert }, auth.Token);
        var input = new BufferedStream(ssl, 64 * 1024);
        Device? dev = null;
        var fid = "";
        Task<string?>? next = null; // beim Koppeln schon begonnenes Lesen der nächsten Zeile
        while (true)
        {
            // Ohne Anmeldung nicht ewig offen halten (nach dem Koppeln länger: am Handy vergleicht noch jemand die Zahl)
            var read = next ?? ReadLine(input);
            var line = dev != null ? await read : await read.WaitAsync(TimeSpan.FromSeconds(next != null ? 300 : 30));
            next = null;
            if (line == null) return;
            var req = JsonNode.Parse(line)?.AsObject() ?? throw new InvalidDataException();
            var op = (string?)req["op"];
            if (op == "pair")
            {
                next = await Pair(client, ssl, input, req);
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
                    continue; // abmelden darf es sich trotzdem
                }
                try { await Task.Run(SameFolder).WaitAsync(TimeSpan.FromSeconds(5)); }
                catch (TimeoutException) { } // ausgeschaltetes NAS: antworten, die Liste meldet dann „Ordner fehlt“, Fotos und Abmelden gehen trotzdem
                lock (Settings.Lock)
                {
                    dev.LastSeen = DateTime.Now;
                    fid = App.Settings.FolderId;
                }
                Activity.Seen(dev.Name);
                await Reply(ssl, new { ok = true, name = Environment.MachineName, fid, rev = Interlocked.Read(ref Activity.Rev), wait = true, now = true, hash = true, cam = !SafePath.Overlap(Root, App.Settings.CameraFolder) });
                continue;
            }
            if (dev == null || !MayGoOn(App.Settings, dev, fid, op)) return;
            if (op is "put" or "del" && !StillSame() && !MayGoOn(App.Settings, dev, fid, op)) return;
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
                    if (!await List(ssl, () => MayGoOn(App.Settings, dev, fid, op))) return;
                    break;
                case "get":
                    await Get(ssl, req);
                    break;
                case "hash":
                    await Hash(ssl, req);
                    break;
                case "put":
                    await Put(client, dev, ssl, input, req);
                    break;
                case "del":
                    await Del(ssl, req);
                    break;
                case "unpair":
                    Unpair(dev);
                    await Reply(ssl, new { ok = true });
                    return;
                default:
                    return;
            }
        }
    }

    /// <summary>Gerät vergessen, auch in der Anzeige; die neue Revision weckt seine Warte-Anfrage, damit es das gleich erfährt.</summary>
    public static void Unpair(Device dev)
    {
        lock (Settings.Lock) App.Settings.Devices.Remove(dev);
        Activity.Forget(dev.Name);
        Interlocked.Increment(ref Activity.Rev);
        App.Settings.Save();
    }

    private static long _checked;

    /// <summary><see cref="Settings.SameFolder"/> beim Schreiben, höchstens einmal je Sekunde: bei vielen kleinen Dateien zählt jeder Zugriff, und so schnell wechselt niemand einen Stick.</summary>
    private bool StillSame()
    {
        var now = Environment.TickCount64;
        if (now - Interlocked.Read(ref _checked) < 1000) return true;
        Interlocked.Exchange(ref _checked, now);
        return SameFolder();
    }

    /// <summary><see cref="Settings.SameFolder"/>; ein anderer wird gleich beobachtet, bisher war es der alte.</summary>
    private bool SameFolder()
    {
        if (App.Settings.SameFolder(App.Settings.Save)) return true;
        Watch();
        return false;
    }

    /// <summary>Entkoppelt, angehalten oder anderer Ordner gewählt: gilt ab der nächsten Datei, nicht erst ab der nächsten Verbindung.</summary>
    internal static bool MayGoOn(Settings set, Device dev, string fid, string? op)
    {
        lock (Settings.Lock)
            return set.Devices.Contains(dev) && (op is "rev" or "wait" or "unpair" || !set.Paused && set.FolderId == fid);
    }

    /// <summary>Antwortet, sobald sich im Ordner etwas getan hat und 0,5 s Ruhe ist (eine Kopie vieler Dateien = ein Abgleich).</summary>
    /// <param name="max">Höchstens so viele Sekunden offen halten; neue Apps schicken 240 (schont den Akku), alte nichts (20).</param>
    private async Task<long> WaitForChange(long since, int max)
    {
        var until = DateTime.UtcNow.AddSeconds(Math.Clamp(max, 1, 300));
        long rev;
        for (var i = 1; (rev = Interlocked.Read(ref Activity.Rev)) == since && DateTime.UtcNow < until; i++)
        {
            await Task.Delay(100, _cts.Token);
            if (i % 50 == 0) Heal();
        }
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

    private int _pairing;

    /// <summary>
    /// Zwei Schritte: das Handy schickt den Hash seines Schlüssels, der PC antwortet mit Zufall, erst dann kommt der Schlüssel. Aus allem zusammen entsteht die Zahl.
    /// Wer dazwischen sitzt, muss sich so festlegen, bevor er die Zahl der anderen Seite treffen kann.
    /// </summary>
    /// <returns>Die schon begonnene nächste Zeile (sie verrät während der Rückfrage, ob das Handy noch da ist).</returns>
    private async Task<Task<string?>?> Pair(TcpClient client, Stream s, Stream input, JsonObject req)
    {
        var name = ((string?)req["name"] ?? "Handy").Trim();
        if (name.Length > 60) name = name[..60];
        if ((string?)req["commit"] is not { Length: 64 } commit) // App vor 1.5.0: ohne Festlegung wird nicht mehr gekoppelt
        {
            await Reply(s, new { ok = false, error = "old" });
            return null;
        }
        // Nur ein Koppel-Fenster zur Zeit: sonst öffnet jedes Gerät im WLAN mit vielen Anfragen viele Fenster, und ein falscher Klick koppelt es
        if (Interlocked.CompareExchange(ref _pairing, 1, 0) != 0)
        {
            await Reply(s, new { ok = false, error = "busy" });
            return null;
        }
        var ok = false;
        string token;
        Task<string?> next;
        try
        {
            var nonce = Convert.ToHexString(System.Security.Cryptography.RandomNumberGenerator.GetBytes(16));
            await Reply(s, new { ok = true, nonce });
            var line = await ReadLine(input).WaitAsync(TimeSpan.FromSeconds(15), _cts.Token);
            token = (string?)JsonNode.Parse(line ?? "{}")?["token"] ?? "";
            if (token.Length is < 32 or > 200 || !Settings.Hash(token).Equals(commit, StringComparison.OrdinalIgnoreCase)) throw new InvalidDataException("token");
            next = ReadLine(input);
            try { KeepAlive(client, 10, 5, 3); } catch (SocketException) { } // WLAN weg, während jemand vergleicht: Fenster nach 25 s zu statt erst nach 2 min
            using var gone = new CancellationTokenSource();
            var ask = _askPair(name, Cert.PairCode(_fp, token, nonce), gone.Token);
            if (await Task.WhenAny(ask, next) == ask) ok = await ask && !next.IsCompleted;
            else gone.Cancel(); // Handy hat abgebrochen: Fenster zu, nichts speichern
        }
        finally
        {
            // Jeder Versuch ohne Kopplung kostet eine Sekunde: sonst ließe sich der erste Schritt so lange wiederholen, bis der Zufall passt
            if (!ok) await Task.Delay(1000);
            Interlocked.Exchange(ref _pairing, 0);
        }
        if (ok)
        {
            lock (Settings.Lock)
            {
                App.Settings.Devices.Add(new Device { Name = name, TokenHash = Settings.Hash(token), Paired = DateTime.Now });
            }
            App.Settings.Save();
        }
        try { KeepAlive(client, 60, 10, 6); } catch (SocketException) { }
        await Reply(s, ok ? new { ok = true, name = Environment.MachineName } : (object)new { ok = false, error = "denied" });
        return next;
    }

    /// <param name="still">Gilt der Ordner noch? Ein totes Netzlaufwerk lässt lange warten; wird inzwischen ein anderer gewählt, passte dessen Liste nicht zum Stand am Handy.</param>
    private async Task<bool> List(Stream s, Func<bool> still)
    {
        var root = Root;
        bool there;
        try { there = await Task.Run(() => Directory.Exists(root)).WaitAsync(TimeSpan.FromSeconds(10)); }
        catch (TimeoutException) { there = false; } // ausgeschaltetes NAS: Windows wartet länger als das Handy
        if (!there)
        {
            _missing = true;
            await Reply(s, new { ok = false, error = "nofolder" }); // nie eine leere Liste melden, sonst löscht das Handy alles
            return true;
        }
        Heal();
        var (files, unread) = Scan(root);
        if (!SameFolder() || !still()) return false; // beim Lesen ausgetauscht: das Handy fragt neu
        if (unread.Contains("")) await Reply(s, new { ok = false, error = "nofolder" });
        else await Reply(s, new { ok = true, files, unread });
        return true;
    }

    internal sealed record Entry(string p, long s, long m);

    /// <summary>
    /// Alle Dateien und die Ordner, die sich nicht (ganz) lesen ließen ("" = der Air-Ordner selbst): das Handy lässt darin alles, wie es ist, statt es für gelöscht zu halten.
    /// Versteckte Dateien gehören dazu (sonst löscht das Handy sie, sobald man am PC einen Ordner versteckt); Systemdateien nicht.
    /// </summary>
    internal static (List<Entry> Files, List<string> Unread) Scan(string root)
    {
        var files = new List<Entry>();
        var unread = new List<string>();
        var opt = new EnumerationOptions { IgnoreInaccessible = false, AttributesToSkip = FileAttributes.System };
        var open = new Stack<DirectoryInfo>([new DirectoryInfo(root)]);
        while (open.TryPop(out var dir))
            try
            {
                foreach (var e in dir.EnumerateFileSystemInfos("*", opt))
                {
                    if (SafePath.Ignored(e.Name)) continue;
                    if (e is FileInfo f) files.Add(new(SafePath.Relative(root, f.FullName), f.Length, new DateTimeOffset(f.LastWriteTimeUtc).ToUnixTimeMilliseconds()));
                    else open.Push((DirectoryInfo)e);
                }
            }
            catch (Exception e) when (e is IOException or UnauthorizedAccessException)
            {
                unread.Add(dir.FullName.Length <= root.Length ? "" : SafePath.Relative(root, dir.FullName));
            }
        return (files, unread);
    }

    /// <summary>Prüfsumme einer Datei in der Fassung, die das Handy kennt: gleich große mit anderer Zeit vergleicht es so beim ersten Treffen, ohne sie zu laden.</summary>
    private static async Task Hash(Stream s, JsonObject req)
    {
        var full = SafePath.Resolve(Root, (string?)req["p"]);
        try
        {
            if (full == null) throw new FileNotFoundException();
            await using var fs = new FileStream(full, FileMode.Open, FileAccess.Read, FileShare.ReadWrite | FileShare.Delete, 1 << 16, FileOptions.SequentialScan);
            bool Same() => fs.Length == (long?)req["s"] && new DateTimeOffset(File.GetLastWriteTimeUtc(full)).ToUnixTimeMilliseconds() == (long?)req["m"];
            var h = Same() && fs.Length <= 64 << 20 ? Convert.ToHexStringLower(await System.Security.Cryptography.SHA256.HashDataAsync(fs)) : null;
            await Reply(s, h != null && Same() ? new { ok = true, h } : (object)new { ok = false, error = "changed" });
        }
        catch (Exception e) when (e is IOException or UnauthorizedAccessException)
        {
            await Reply(s, new { ok = false, error = e is FileNotFoundException ? "missing" : "busy" });
        }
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
        catch (Exception e)
        {
            // Gesperrt oder kein Leserecht ist nicht „weg“: das Handy nennt solche Dateien beim Namen
            await Reply(s, new { ok = false, error = e is FileNotFoundException or DirectoryNotFoundException && Directory.Exists(Root) ? "missing" : "busy" });
            return;
        }
        await using (fs)
        {
            var size = fs.Length;
            var offset = Math.Clamp((long?)req["o"] ?? 0, 0, size);
            var m = new DateTimeOffset(File.GetLastWriteTimeUtc(full!)).ToUnixTimeMilliseconds();
            // Das Handy sagt, welche Fassung es erwartet: ist es eine andere (Datei wächst gerade), nicht umsonst ganz schicken
            if ((long?)req["s"] is { } es && (long?)req["m"] is { } em && (es != size || em != m))
            {
                await Reply(s, new { ok = false, error = "changed" });
                return;
            }
            var framed = (bool?)req["f"] == true && size - offset > 1 << 20;
            // Kleines ganz lesen, bevor die Antwort geht: ein Lesefehler (gesperrter Bereich, defekter Sektor) trifft so nur diese Datei und nicht den ganzen Abgleich
            byte[]? small = null;
            if (size - offset <= 1 << 20)
                try
                {
                    small = new byte[size - offset];
                    fs.Position = offset;
                    await fs.ReadExactlyAsync(small);
                }
                catch (IOException e)
                {
                    await Reply(s, new { ok = false, error = e is EndOfStreamException ? "changed" : "busy" });
                    return;
                }
            await Reply(s, framed ? new { ok = true, s = size, m, f = true } : (object)new { ok = true, s = size, m });
            fs.Position = offset;
            var t = Activity.Add(Path.GetFileName(full!), Direction.ToPhone, size, offset);
            // Die offene Datei ließe sich auch nach dem Verschieben oder Löschen zu Ende lesen: nachsehen, sonst geht sie ganz ans Handy, nur um dort gelöscht zu werden.
            // Ist der ganze Ordner weg (Stick abgezogen), ist sie nicht gelöscht: weiterlesen, bis es scheitert, das Handy setzt später fort
            bool Current()
            {
                var f = new FileInfo(full!);
                return f.Exists ? f.Length == size && new DateTimeOffset(f.LastWriteTimeUtc).ToUnixTimeMilliseconds() == m : !Directory.Exists(Root);
            }
            if (framed)
            {
                if (!await SendFrames(fs, s, size - offset, t, Current)) Activity.Remove(t);
            }
            else await Copy(small != null ? new MemoryStream(small) : fs, s, size - offset, t); // wird die Datei währenddessen kürzer, bricht die Verbindung ab und das Handy versucht es neu
            await s.FlushAsync();
        }
    }

    /// <summary>Nie fortgesetzte halbe Übertragungen nach 7 Tagen weg, wie am Handy.</summary>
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
                        // Fertig Geladenes, das nur noch auf eine am PC offene Datei wartet, trägt schon deren alte Zeit: auch die Erstellzeit zählt
                        if (File.GetLastWriteTimeUtc(f) < old && File.GetCreationTimeUtc(f) < old) File.Delete(f);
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
            string Make(string name, int days, bool hidden = false, int created = 30)
            {
                var f = Path.Combine(sub, name);
                File.WriteAllText(f, "x");
                File.SetCreationTimeUtc(f, DateTime.UtcNow.AddDays(-created));
                File.SetLastWriteTimeUtc(f, DateTime.UtcNow.AddDays(-days));
                if (hidden) File.SetAttributes(f, FileAttributes.Hidden);
                return f;
            }
            var stale = Make($"{SafePath.Own}-part-5-0-alt.mp4", 8, hidden: true);
            var fresh = Make($"{SafePath.Own}-part-5-0-neu.mp4", 1);
            var normal = Make("alt.mp4", 30);
            var ready = Make($"{SafePath.Own}-part-5-0-wartet.mp4", 30, created: 1);
            CleanParts(root);
            if (File.Exists(stale) || !File.Exists(fresh) || !File.Exists(normal) || !File.Exists(ready)) throw new InvalidOperationException("CleanParts: löscht das Falsche");
            // Kamera-Namen: Lücke in der Nummerierung, ähnliche Namen zählen nicht, Free füllt die Lücke
            var img = Path.Combine(sub, "IMG_1.jpg");
            foreach (var n in new[] { "IMG_1.jpg", "IMG_1 (3).jpg", "IMG_1 (x).jpg", "IMG_10 (2).jpg" }) File.WriteAllText(Path.Combine(sub, n), "x");
            var v = Versions(img).Select(Path.GetFileName).Order().ToArray();
            if (!v.SequenceEqual(new[] { "IMG_1 (3).jpg", "IMG_1.jpg" })) throw new InvalidOperationException("Versions: " + string.Join(", ", v));
            if (Path.GetFileName(Free(img)) != "IMG_1 (2).jpg") throw new InvalidOperationException("Free");
            var t = DateTime.UtcNow.AddDays(-3);
            File.SetLastWriteTimeUtc(img, t);
            if (!Same(img, 1, t.AddSeconds(1)) || !Same(img, 1, t.AddHours(1)) || Same(img, 1, t.AddMinutes(5)) || Same(img, 2, t))
                throw new InvalidOperationException("Same");
            // Nur die Fassung aus der Liste ersetzen oder löschen; ohne Angabe (alte App) wie früher
            var em = new DateTimeOffset(File.GetLastWriteTimeUtc(img)).ToUnixTimeMilliseconds();
            if (Changed(img, new JsonObject { ["es"] = 1L, ["em"] = em }) || Changed(img, []) || Changed(img + "x", new JsonObject { ["es"] = 1L, ["em"] = 1L })
                || !Changed(img, new JsonObject { ["es"] = 1L, ["em"] = em + 1 }) || !Changed(img, new JsonObject { ["es"] = -1L, ["em"] = 0L }))
                throw new InvalidOperationException("Changed");
            // Halbe Datei: nach einem Neustart des PCs ein Stück zurück, sonst am Ende weiter
            var half = Path.Combine(sub, "halb");
            File.WriteAllText(half, "x");
            var wrote = File.GetLastWriteTimeUtc(half);
            var wm = new DateTimeOffset(wrote).ToUnixTimeMilliseconds();
            const long Mb = 1 << 20;
            if (ResumeAt(half, 100 * Mb, 200 * Mb, 0, wrote.AddHours(-1)) != 100 * Mb || ResumeAt(half, 100 * Mb, 200 * Mb, 0, wrote.AddHours(1)) != 100 * Mb - FlushEvery
                || ResumeAt(half, Mb, 200 * Mb, 0, wrote.AddHours(1)) != 0 || ResumeAt(half, 1, 1, wm, wrote.AddHours(1)) != 1)
                throw new InvalidOperationException("ResumeAt");
            // Zwei große Dateien zugleich, zusammen mehr als frei: nur eine wird angenommen; ist sie fertig, hat die nächste Platz
            var most = new DriveInfo(Path.GetPathRoot(root)!).AvailableFreeSpace / 5 * 3;
            if (Reserve(half, most, 0, true) is not { } one || Reserve(half, most, 0, true) != null || Reserve(half, most, most, true) is not { } rest) throw new InvalidOperationException("Reserve");
            lock (Incoming) Incoming.Clear();
            Activity.Remove(one);
            Activity.Remove(rest);
            if (!MayCreate(@"D:\Kamera", DriveType.Fixed, false) || !MayCreate(@"\\nas\bilder\Kamera", TypeOf(@"\\nas\bilder\Kamera"), true) || MayCreate(@"Z:\a\Kamera", DriveType.Network, false)
                || MayCreate(@"E:\Kamera", DriveType.Removable, true) || !MayCreate(@"E:\Fotos\Kamera", DriveType.Removable, true)) throw new InvalidOperationException("MayCreate");
            // Anhalten, Ordnerwechsel und Entkoppeln gelten auch für offene Verbindungen
            var set = new Settings { FolderId = "f" };
            var own = new Device { Name = "x" };
            set.Devices.Add(own);
            var go = MayGoOn(set, own, "f", "list") && !MayGoOn(set, own, "alt", "del") && !MayGoOn(set, new Device { Name = "y" }, "f", "rev");
            set.Paused = true;
            if (!go || MayGoOn(set, own, "f", "put") || !MayGoOn(set, own, "f", "wait") || !MayGoOn(set, own, "", "unpair") || MayGoOn(set, own, "", "list")) throw new InvalidOperationException("MayGoOn");
            // Einstellungsdatei beim Start kurz gesperrt: warten statt Kopplungen zu vergessen
            var saved = Path.Combine(root, "settings.json");
            File.WriteAllText(saved, System.Text.Json.JsonSerializer.Serialize(set));
            var held = new FileStream(saved, FileMode.Open, FileAccess.Read, FileShare.None);
            _ = Task.Delay(300).ContinueWith(_ => held.Dispose());
            if (Settings.Load(saved).Devices.Count != 1) throw new InvalidOperationException("Settings.Load");
            held = new FileStream(saved, FileMode.Open, FileAccess.Read, FileShare.None);
            _ = Task.Delay(300).ContinueWith(_ => held.Dispose());
            set.Devices.Clear();
            set.Save(saved);
            if (Settings.Load(saved).Devices.Count != 0) throw new InvalidOperationException("Settings.Save");
            // Ausgetauschter Ordner am selben Pfad bekommt eine neue Kennung, derselbe (auch nach Umbenennen und zurück, oder noch einmal gewählt) behält sie
            var air = Directory.CreateDirectory(Path.Combine(root, "air")).FullName;
            var saves = 0;
            set = new Settings { Folder = air, FolderId = "1" };
            bool Keeps(bool same, string step) => set.SameFolder(() => saves++) == same ? true : throw new InvalidOperationException("SameFolder: " + step);
            Keeps(true, "neu");
            Keeps(true, "noch einmal");
            Directory.Move(air, air + "2");
            Keeps(true, "weg");
            Directory.CreateDirectory(air);
            if (set.FolderId != "1") throw new InvalidOperationException("SameFolder: Kennung");
            Keeps(false, "anderer");
            var second = set.FolderId;
            Keeps(true, "anderer noch einmal");
            Directory.Delete(air, true);
            Directory.Move(air + "2", air);
            Keeps(false, "erster wieder da");
            var third = set.FolderId;
            set.Choose(air.ToUpperInvariant() + Path.DirectorySeparatorChar);
            if (second == "1" || third == second || set.FolderId != third || saves != 3) throw new InvalidOperationException("SameFolder: " + saves);
            // Dazwischen ein schreibgeschützter Stick: auch der Weg zurück zählt als Wechsel
            set.Folder = air;
            Directory.Move(air, air + "2");
            var locked = Directory.CreateDirectory(air);
            var rights = locked.GetAccessControl();
            var noWrite = new System.Security.AccessControl.FileSystemAccessRule(System.Security.Principal.WindowsIdentity.GetCurrent().User!, System.Security.AccessControl.FileSystemRights.CreateFiles, System.Security.AccessControl.AccessControlType.Deny);
            rights.AddAccessRule(noWrite);
            locked.SetAccessControl(rights);
            Keeps(false, "schreibgeschützt");
            Keeps(true, "schreibgeschützt noch einmal");
            Directory.Delete(air, true);
            Directory.Move(air + "2", air);
            Keeps(false, "zurück vom schreibgeschützten");
            third = set.FolderId;
            set.Choose(sub);
            if (set.FolderId == third || set.FolderMark != "") throw new InvalidOperationException("Choose");
            if (Scan(air).Files.Count != 0) throw new InvalidOperationException("SameFolder: Kennung in der Liste");
            // Ordner ohne Leserecht: gemeldet statt still ausgelassen (das Handy hielte den Inhalt sonst für gelöscht)
            var shut = Directory.CreateDirectory(Path.Combine(root, "a", "zu"));
            File.WriteAllText(Path.Combine(shut.FullName, "drin.txt"), "x");
            var deny = new System.Security.AccessControl.FileSystemAccessRule(System.Security.Principal.WindowsIdentity.GetCurrent().User!,
                System.Security.AccessControl.FileSystemRights.ListDirectory, System.Security.AccessControl.AccessControlType.Deny);
            var acl = shut.GetAccessControl();
            acl.AddAccessRule(deny);
            shut.SetAccessControl(acl);
            var (seen, unread) = Scan(root);
            acl.RemoveAccessRule(deny);
            shut.SetAccessControl(acl);
            if (!unread.SequenceEqual(["a/zu"]) || seen.All(f => f.p != "a/alt.mp4") || seen.Any(f => f.p.Contains("part"))) throw new InvalidOperationException("Scan: " + string.Join(", ", unread));
            if (Scan(root).Files.All(f => f.p != "a/zu/drin.txt") || !Scan(root + "-fehlt").Unread.SequenceEqual([""])) throw new InvalidOperationException("Scan");
            // Verlauf: eine lange Übertragung bleibt drin, auch wenn danach 40 kurze fertig werden
            var big = Activity.Add("gross.mp4", Direction.FromPhone, 100);
            for (var i = 0; i < 40; i++) Activity.Add($"f{i}.jpg", Direction.FromPhone, 0);
            if (Activity.Current() != big || Activity.Recent(100).Length > 31) throw new InvalidOperationException("Activity: laufende Übertragung verloren");
        }
        finally
        {
            if (Directory.Exists(root)) Directory.Delete(root, true);
        }
    }

    /// <summary>Halbe Dateien, die gerade ankommen: nach einem WLAN-Abriss hält die tote Verbindung ihre sonst bis zu 2 min gesperrt, das Handy ist längst zurück.</summary>
    private static readonly ConcurrentDictionary<string, (TcpClient Client, Device Dev)> Writing = new(StringComparer.OrdinalIgnoreCase);

    /// <summary>Öffnet die halbe Datei; hält sie noch eine frühere Verbindung desselben Handys, wird die beendet.</summary>
    private static async Task<FileStream> OpenPart(string part, TcpClient client, Device dev)
    {
        var taken = false;
        for (var i = 0; ; i++)
            try
            {
                return new FileStream(part, FileMode.OpenOrCreate, FileAccess.Write, FileShare.None, 1 << 16);
            }
            catch (IOException) when (i < 30 && (taken || Writing.TryGetValue(part, out var w) && w.Client != client && w.Dev == dev))
            {
                if (Writing.TryGetValue(part, out var old) && old.Client != client) old.Client.Close();
                taken = true;
                await Task.Delay(100);
            }
    }

    /// <summary>So viel geht höchstens verloren, wenn der PC mitten im Empfang ausgeht: so oft wird bis auf den Datenträger geschrieben.</summary>
    private const int FlushEvery = 32 << 20;

    /// <summary>
    /// Ab wo weiter? Lief der PC seither neu an (Stromausfall), kann das Ende der halben Datei aus Nullen bestehen: das letzte Stück noch einmal holen.
    /// Ganz Empfangenes mit der richtigen Zeit ist durchgeschrieben.
    /// </summary>
    internal static long ResumeAt(string part, long length, long size, long m, DateTime started) =>
        length > size ? size
        : File.GetLastWriteTimeUtc(part) >= started || Same(part, size, Utc(m)) ? length
        : Math.Max(0, length - FlushEvery);

    private static async Task Put(TcpClient client, Device dev, Stream s, Stream input, JsonObject req)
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
        if (!cam && Changed(full, req)) // gleich zu Beginn: nicht erst ein großes Video schicken lassen
        {
            if (now) await Skip(input, size);
            await Reply(s, new { ok = false, error = "changed" });
            return;
        }
        if (cam)
        {
            bool there;
            try
            {
                // Im Hintergrund mit Grenze: ein ausgeschaltetes NAS lässt Windows länger warten als das Handy
                there = await Task.Run(() =>
                {
                    if (!Directory.Exists(root) && !MayCreate(root, TypeOf(root), Directory.Exists(Path.GetDirectoryName(root)))) throw new DirectoryNotFoundException();
                    return m > 0 && Known(full, size, Utc(m));
                }).WaitAsync(TimeSpan.FromSeconds(10));
            }
            catch (Exception e) when (e is IOException or UnauthorizedAccessException or TimeoutException)
            {
                if (now) await Skip(input, size);
                await Reply(s, new { ok = false, error = "busy" });
                return;
            }
            if (there) // schon da (neu gekoppelt, App neu installiert): nichts schicken lassen
            {
                if (now) await Skip(input, size);
                else await Reply(s, new { ok = true, o = size, f = false });
                await Reply(s, new { ok = true, m });
                return;
            }
        }
        var dir = Path.GetDirectoryName(full)!;
        // Größe, Zeit und Name als kurzer Hash im Namen (wie am Handy, sonst über 255 Zeichen): fortgesetzt wird nur dieselbe Fassung
        var key = System.Security.Cryptography.SHA256.HashData(System.Text.Encoding.UTF8.GetBytes($"{size}|{m}|{Path.GetFileName(full)}"));
        var part = Path.Combine(dir, $"{SafePath.Own}-part-{Convert.ToHexString(key)[..24]}");
        // Möglichst wenige Dateisystem-Aufrufe je Datei (jeder kostet, mit Virenscanner erst recht): bei vielen kleinen Dateien zählt das
        var big = size >= 1 << 20;
        FileStream? fs = null;
        long have;
        try
        {
            if (!cam && !Directory.Exists(root)) throw new DirectoryNotFoundException(); // Air-Ordner gerade verschwunden: nicht mit einer einzigen Datei neu anlegen
            Directory.CreateDirectory(dir);
            fs = await OpenPart(part, client, dev);
            have = now || fs.Length == 0 ? 0 : ResumeAt(part, fs.Length, size, m, DateTime.UtcNow.AddMilliseconds(-Environment.TickCount64));
            if (big) File.SetAttributes(part, FileAttributes.Hidden); // dauert länger: im Explorer unsichtbar, bis sie fertig ist
            fs.SetLength(have);
            fs.Position = have;
        }
        catch (Exception e) when (e is IOException or UnauthorizedAccessException) // z. B. Name zu lang, kein Schreibrecht, Laufwerk weg: nur diese Datei auslassen
        {
            if (fs != null) await fs.DisposeAsync();
            if (now) await Skip(input, size);
            await Reply(s, new { ok = false, error = "busy" });
            return;
        }
        if (Reserve(full, size, have, big) is not { } t)
        {
            await fs.DisposeAsync();
            if (have == 0) TryDelete(part);
            await Reply(s, new { ok = false, error = "space" });
            return;
        }
        if (big) Writing[part] = (client, dev);
        var received = false;
        Exception? bad = null; // Schreiben am PC gescheitert (Laufwerk voll, abgezogen): kein Netzfehler
        try
        {
            var framed = !now && (bool?)req["f"] == true;
            if (!now) await Reply(s, new { ok = true, o = have, f = framed });
            bad = await Copy(input, fs, size - have, t, keepReading: true, framed);
            received = true;
            if (bad == null)
            {
                await fs.FlushAsync();
                if (big) fs.Flush(true); // „ok“ heißt für das Handy: liegt sicher am PC
                File.SetLastWriteTimeUtc(fs.SafeFileHandle, m > 0 ? Utc(m) : DateTime.UtcNow);
            }
        }
        catch (Exception e) when (received && e is IOException or UnauthorizedAccessException or ArgumentException) // alles gelesen: es lag am Schreiben
        {
            bad = e;
            Interlocked.Decrement(ref Activity.Finished);
        }
        finally
        {
            t.Ended = true;
            lock (Incoming) Incoming.RemoveAll(x => x.T == t);
            try { await fs.DisposeAsync(); }
            catch (IOException e) { bad ??= e; }
            if (big) Writing.TryRemove(new(part, (client, dev)));
        }
        if (bad != null)
        {
            Activity.Remove(t);
            if (bad is not SenderFailed) TryDelete(part); // sonst beim nächsten Mal hier weiter
            await Reply(s, new { ok = false, error = bad is OperationCanceledException ? "changed" : bad is SenderFailed ? "busy" : "space" });
            return;
        }
        var known = false;
        try
        {
            if (big) File.SetAttributes(part, FileAttributes.Normal);
            if (cam)
            {
                // „Name (2).jpg“ … sind Fotos gleichen Namens; dasselbe Foto erneut: verwerfen; am Handy bearbeitet: zuletzt geschickte Fassung (ws/wm) ersetzen
                var names = Versions(full);
                var at = File.GetLastWriteTimeUtc(part);
                known = names.Any(f => Same(f, size, at));
                if (!known)
                {
                    var was = (long?)req["ws"] is { } ws && (long?)req["wm"] is { } wm
                        ? names.FirstOrDefault(f => Same(f, ws, Utc(wm))) : null;
                    full = was ?? (File.Exists(full) ? Free(full) : full);
                }
            }
            if (known) File.Delete(part);
            else
            {
                if (!cam && Changed(full, req)) // während der Übertragung am PC gespeichert: beide Fassungen behalten, der nächste Abgleich sieht den Konflikt
                {
                    File.Delete(part);
                    Activity.Remove(t);
                    Interlocked.Decrement(ref Activity.Finished);
                    await Reply(s, new { ok = false, error = "changed" });
                    return;
                }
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
        if (!Directory.Exists(Root)) // Stick abgezogen: nicht gelöscht, nur gerade nicht da
        {
            await Reply(s, new { ok = false, error = "busy" });
            return;
        }
        if (full != null && File.Exists(full))
        {
            if (Changed(full, req))
            {
                await Reply(s, new { ok = false, error = "changed" });
                return;
            }
            if (!Recycle.File(Root, full)) // z. B. am PC offen: nicht als gelöscht melden, das Handy versucht es später noch einmal
            {
                await Reply(s, new { ok = false, error = "busy" });
                return;
            }
            Activity.Add(Path.GetFileName(full), Direction.Deleted, 0);
            Recycle.EmptyParents(Root, full);
        }
        await Reply(s, new { ok = true });
    }

    /// <summary>
    /// Ist die Datei am PC eine andere als die, die das Handy laut Liste ersetzen oder löschen will (es/em, -1 = gab es nicht)? Apps vor 1.5.0 schicken das nicht.
    /// </summary>
    internal static bool Changed(string full, JsonObject req)
    {
        if ((long?)req["es"] is not { } es) return false;
        var f = new FileInfo(full);
        if (!f.Exists) return false; // inzwischen weg: nichts, was verloren gehen könnte
        return f.Length != es || new DateTimeOffset(f.LastWriteTimeUtc).ToUnixTimeMilliseconds() != ((long?)req["em"] ?? 0);
    }

    private static readonly List<(string Drive, Transfer T)> Incoming = [];

    /// <summary>Platz für eine große Datei belegen und sie anzeigen, null = passt nicht. Was andere Verbindungen gerade noch erwarten, zählt mit: sonst füllten acht Videos zugleich das Laufwerk, und keines käme an.</summary>
    private static Transfer? Reserve(string full, long size, long have, bool big)
    {
        lock (Incoming)
        {
            var drive = (Path.GetPathRoot(full) ?? "").ToUpperInvariant();
            if (big && !Fits(full, size, size - have + Incoming.Where(x => x.Drive == drive).Sum(x => x.T.Total - Interlocked.Read(ref x.T.Done)))) return null;
            var t = Activity.Add(Path.GetFileName(full), Direction.FromPhone, size, have);
            if (big) Incoming.Add((drive, t));
            return t;
        }
    }

    /// <summary>Passt die Datei noch auf das Laufwerk? Vorher fragen statt jedes Mal bis zur Grenze übertragen (FAT32: höchstens 4 GB je Datei).</summary>
    private static bool Fits(string full, long size, long missing)
    {
        try
        {
            var d = new DriveInfo(Path.GetPathRoot(full)!);
            return d.AvailableFreeSpace >= missing && (size <= uint.MaxValue || d.DriveFormat != "FAT32");
        }
        catch (Exception e) when (e is ArgumentException or IOException or UnauthorizedAccessException)
        {
            return true; // z. B. Netzpfad ohne Buchstaben: einfach versuchen
        }
    }

    private static void TryDelete(string f)
    {
        try { File.Delete(f); }
        catch (Exception e) when (e is IOException or UnauthorizedAccessException) { } // räumt CleanParts nach einer Woche weg
    }

    /// <summary>Das Handy konnte die Datei nicht weiterlesen.</summary>
    private sealed class SenderFailed : Exception;

    private static async Task Skip(Stream from, long count)
    {
        if (count is < 0 or > 1 << 20) throw new IOException("put"); // so viel schickt das Handy nie ohne Rückfrage: Verbindung beenden
        var buf = new byte[(int)count];
        await from.ReadExactlyAsync(buf);
    }

    /// <param name="keepReading">Scheitert das Schreiben, den Rest trotzdem lesen, damit die Verbindung weiter passt.</param>
    /// <param name="framed">Kommt in Stücken; bricht das Handy ab, ist das Ergebnis eine <see cref="OperationCanceledException"/>.</param>
    /// <returns>Der Schreibfehler, sonst null.</returns>
    private static async Task<Exception?> Copy(Stream from, Stream to, long count, Transfer t, bool keepReading = false, bool framed = false)
    {
        Exception? bad = null;
        var piece = framed ? 0 : count;
        var loose = 0; // seit dem letzten Durchschreiben
        var buf = ArrayPool<byte>.Shared.Rent(256 * 1024);
        try
        {
            while (count > 0 || framed)
            {
                if (framed && piece == 0)
                {
                    await from.ReadExactlyAsync(buf.AsMemory(0, 4));
                    piece = BinaryPrimitives.ReadInt32BigEndian(buf);
                    if (piece < 0) return bad ??= piece == -2 ? new SenderFailed() : new OperationCanceledException();
                    if (piece > count || piece == 0 && count > 0) throw new InvalidDataException("Länge");
                    if (piece == 0) break;
                }
                var n = await from.ReadAsync(buf.AsMemory(0, (int)Math.Min(buf.Length, piece)));
                if (n == 0) throw new EndOfStreamException();
                try
                {
                    if (bad == null) await to.WriteAsync(buf.AsMemory(0, n));
                    if (bad == null && to is FileStream file && (loose += n) >= FlushEvery)
                    {
                        file.Flush(true);
                        loose = 0;
                    }
                }
                catch (Exception e) when (keepReading && e is IOException or UnauthorizedAccessException)
                {
                    bad = e;
                }
                count -= n;
                piece -= n;
                Interlocked.Add(ref t.Done, n);
            }
            return bad;
        }
        finally
        {
            if (bad == null && t.Done >= t.Total) Interlocked.Increment(ref Activity.Finished);
            t.Ended = true; // auch bei Abbruch: sonst bliebe der Fortschritt ewig stehen
            ArrayPool<byte>.Shared.Return(buf);
        }
    }

    /// <summary>Schickt in Stücken und sieht alle 0,5 s und am Ende nach, ob die Datei noch dieselbe ist; sonst Abbruch (false), die Verbindung passt weiter.</summary>
    private static async Task<bool> SendFrames(Stream from, Stream to, long count, Transfer t, Func<bool> current)
    {
        const int Head = 4, Size = 256 * 1024;
        var buf = ArrayPool<byte>.Shared.Rent(Head + Size);
        try
        {
            var failed = false;
            var check = Environment.TickCount64 + 500;
            while (count > 0)
            {
                if (Environment.TickCount64 >= check)
                {
                    if (!current()) break;
                    check = Environment.TickCount64 + 500;
                }
                int n;
                try
                {
                    n = await from.ReadAsync(buf.AsMemory(Head, (int)Math.Min(Size, count)));
                }
                catch (IOException) // gesperrter Bereich, defekter Sektor, Stick abgezogen: nur diese Datei fällt aus, das Handy behält den Anfang
                {
                    failed = true;
                    break;
                }
                if (n == 0) break; // inzwischen kürzer
                BinaryPrimitives.WriteInt32BigEndian(buf, n);
                await to.WriteAsync(buf.AsMemory(0, Head + n)); // zusammen: ein TLS-Aufruf je Stück
                count -= n;
                Interlocked.Add(ref t.Done, n);
            }
            var ok = count == 0 && current();
            BinaryPrimitives.WriteInt32BigEndian(buf, ok ? 0 : failed ? -2 : -1);
            await to.WriteAsync(buf.AsMemory(0, Head));
            if (ok) Interlocked.Increment(ref Activity.Finished);
            return ok;
        }
        finally
        {
            t.Ended = true;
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

    /// <summary>„Name.ext“ und alle vorhandenen „Name (2).ext“, „Name (3).ext“ …, auch mit Lücken (eine dazwischen gelöscht).</summary>
    internal static List<string> Versions(string full)
    {
        var list = new List<string>();
        var dir = Path.GetDirectoryName(full)!;
        var name = Path.GetFileNameWithoutExtension(full);
        var ext = Path.GetExtension(full);
        // Meist gibt es weder „Name.ext“ noch „Name (2).ext“: dann nicht den ganzen Ordner lesen (10.000 Fotos neu eingerichtet = 10.000-mal)
        if (File.Exists(full)) list.Add(full);
        else if (!File.Exists(Path.Combine(dir, $"{name} (2){ext}"))) return list;
        var pattern = new Regex("^" + Regex.Escape(name) + @" \(\d+\)" + Regex.Escape(ext) + "$", RegexOptions.IgnoreCase);
        list.AddRange(Directory.EnumerateFiles(dir, name + " (*)" + ext).Where(f => pattern.IsMatch(Path.GetFileName(f))));
        return list;
    }

    private static DateTime Utc(long ms) => DateTimeOffset.FromUnixTimeMilliseconds(Math.Clamp(ms, DateTimeOffset.MinValue.ToUnixTimeMilliseconds(), DateTimeOffset.MaxValue.ToUnixTimeMilliseconds())).UtcDateTime;

    /// <summary>Liegt genau dieses Foto schon da, unter seinem Namen oder als „Name (2)“?</summary>
    private static bool Known(string full, long size, DateTime utc) => File.Exists(full) && Same(full, size, utc) || Directory.Exists(Path.GetDirectoryName(full)) && Versions(full).Any(f => Same(f, size, utc));

    /// <summary>
    /// Fehlenden Kamera-Ordner anlegen? Auf festen Laufwerken immer, sonst nur, wenn der Ordner darüber da ist (z. B. „Bilder“ auf dem NAS).
    /// Direkt auf einem Stick nicht: dort steckt dann wohl ein anderer unter demselben Buchstaben.
    /// </summary>
    private static bool MayCreate(string dir, DriveType type, bool parentThere) =>
        type == DriveType.Fixed || parentThere && (type != DriveType.Removable || Path.GetDirectoryName(dir) != Path.GetPathRoot(dir));

    private static DriveType TypeOf(string path)
    {
        try { return new DriveInfo(Path.GetPathRoot(path)!).DriveType; }
        catch (ArgumentException) { return DriveType.Network; } // Netzpfad ohne Buchstaben
    }

    /// <summary>Gleiche Größe und Zeit (2 s Spielraum für FAT; genau 1 h daneben = Zeitumstellung auf FAT, wie am Handy).</summary>
    private static bool Same(string f, long size, DateTime utc)
    {
        try
        {
            var d = Math.Abs((File.GetLastWriteTimeUtc(f) - utc).TotalSeconds);
            return new FileInfo(f).Length == size && (d < 2 || Math.Abs(d - 3600) < 2);
        }
        catch (IOException) { return false; }
    }

    /// <summary>„Name (2).jpg“, „Name (3).jpg“ … der erste freie.</summary>
    internal static string Free(string full)
    {
        var dir = Path.GetDirectoryName(full)!;
        var name = Path.GetFileNameWithoutExtension(full);
        var ext = Path.GetExtension(full);
        for (var i = 2; ; i++)
        {
            var next = Path.Combine(dir, $"{name} ({i}){ext}");
            if (!File.Exists(next)) return next;
        }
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
