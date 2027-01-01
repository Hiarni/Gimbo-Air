using Process = System.Diagnostics.Process;
using ProcessStartInfo = System.Diagnostics.ProcessStartInfo;
using System.Net.Http;
using System.Windows;
using GimboAir.App.Services;

namespace GimboAir.App;

/// <summary>Läuft still im Infobereich: wartet auf das Handy, antwortet im WLAN, Fenster nur für Flyout, Einstellungen und Koppeln.</summary>
public partial class App : Application
{
    private SingleInstance? _single;
    private Tray? _tray;
    private readonly System.Windows.Threading.DispatcherTimer _progress = new() { Interval = TimeSpan.FromMilliseconds(300) };
    private SettingsWindow? _window;
    private Server? _server;
    private Discovery? _discovery;
    private readonly System.Windows.Threading.DispatcherTimer _updateTimer = new() { Interval = TimeSpan.FromHours(6) };
    private readonly System.Windows.Threading.DispatcherTimer _binTimer = new() { Interval = TimeSpan.FromHours(1) };
    private static readonly HttpClient Http = AppUpdate.CreateClient();

    // Entwickler-Fassung und Test-Instanzen (eigener Einstellungs-Ordner) tauschen nichts aus und legen keine Verknüpfung an
#if DEBUG
    private static readonly bool Dev = true;
#else
    private static readonly bool Dev = Environment.GetEnvironmentVariable("GIMBO_AIR_HOME") is { Length: > 0 };
#endif

    /// <summary>Neuere Version auf GitHub, sonst null.</summary>
    public static AppRelease? Update { get; private set; }
    public static DateTime? UpdateChecked { get; private set; }
    public static string? UpdateError { get; private set; }
    public static bool Updating { get; private set; }
    public static event Action? UpdateChanged;

    public static Settings Settings { get; private set; } = new();

    public static App Me => (App)Current;

    protected override void OnStartup(StartupEventArgs e)
    {
        base.OnStartup(e);
        // Ein Fehler in einem Fenster darf das Hintergrundprogramm nicht beenden: festhalten und weiterlaufen
        DispatcherUnhandledException += (_, x) =>
        {
            Log(x.Exception);
            x.Handled = true;
        };
        AppDomain.CurrentDomain.UnhandledException += (_, x) => Log(x.ExceptionObject);
        System.Windows.Forms.Application.ThreadException += (_, x) => Log(x.Exception); // Klick aufs Symbol: statt Fehlerfenster nur festhalten
        // .NET entpackt die WPF-DLLs nach %TEMP%\.net; räumt Windows dort auf, fehlen sie beim ersten Klick (DllNotFoundException). Geladen sind sie gesperrt
        foreach (var dll in new[] { "vcruntime140_cor3", "wpfgfx_cor3", "PresentationNative_cor3", "D3DCompiler_47_cor3", "PenImc_cor3" })
            System.Runtime.InteropServices.NativeLibrary.TryLoad(dll, typeof(App).Assembly, null, out _);
#if DEBUG
        // README-Bilder in beiden Sprachen (vor dem ersten L.T)
        if (e.Args.Contains("--en")) System.Globalization.CultureInfo.CurrentUICulture = new("en-US");
#endif
        if (e.Args.FirstOrDefault() == "--selfcheck") // Bau bei GitHub: Pfad-Schutz der fertigen EXE prüfen (Ende-Code 0 = gut)
        {
            try
            {
                Cert.SelfCheck();
                SafePath.SelfCheck();
                Recycle.SelfCheck();
                Server.SelfCheck();
                AppUpdate.SelfCheck();
                Shutdown(0);
            }
            catch (Exception x)
            {
                Console.Error.WriteLine(x.Message);
                Shutdown(1);
            }
            return;
        }
#if DEBUG
        SafePath.SelfCheck();
#endif
        if (e.Args.FirstOrDefault() == "--send") // Explorer › Senden an › Gimbo Air: kopieren und gleich wieder beenden
        {
            var to = Settings.Load().Folder;
            if (Directory.Exists(to)) Recycle.CopyInto(e.Args.Skip(1), to);
            else Tray.TellMissing(to);
            Shutdown();
            return;
        }
        _single = new SingleInstance(e.Args.Contains("--nach-update") ? TimeSpan.FromSeconds(20) : default);
        if (!_single.IsFirst)
        {
            _single.SignalFirst();
            Shutdown();
            return;
        }
        _single.OnShow(() => Dispatcher.Invoke(ShowSettings));
        var first = Settings.FirstStart;
        Settings = Settings.Load();
        // Nur beim allerersten Start anlegen: fehlt der Ordner später (umbenannt, Laufwerk weg), sähe ein leerer für das Handy aus wie „alles gelöscht“
        if (first)
            try
            {
                Directory.CreateDirectory(Settings.Folder);
                Settings.Save();
            }
            catch (Exception x) when (x is IOException or UnauthorizedAccessException)
            {
                // z. B. Dokumente umgeleitet und nicht erreichbar: in den Einstellungen einen anderen wählen
            }
        var cert = Cert.LoadOrCreate();
        _server = new Server(cert, (name, code, gone) => Dispatcher.InvokeAsync(() => PairWindow.Ask(name, code, gone)).Task.Unwrap());
        _discovery = new Discovery(_server.Port, Cert.Fingerprint(cert));
        _tray = new Tray();
        _progress.Tick += (_, _) => ProgressToast.Tick();
        _progress.Start();
        if (Environment.ProcessPath is { } exe) AppUpdate.CleanupOld(exe);
        Recycle.Days = Recycle.Steps.Contains(Settings.BinDays) ? Settings.BinDays : 30;
        Task.Run(() =>
        {
            Server.CleanParts(Settings.Folder, Settings.CameraFolder);
            Recycle.Purge(Settings.Folder, Settings.CameraFolder);
        });
        _binTimer.Tick += (_, _) => Task.Run(() => // läuft der PC wochenlang
        {
            Server.CleanParts(Settings.Folder, Settings.CameraFolder);
            Recycle.Purge(Settings.Folder, Settings.CameraFolder);
        });
        _binTimer.Start();
        if (!Dev) SendTo.Apply(Settings.SendTo);
#if DEBUG
        var demo = e.Args.Contains("--demo"); // README-Bilder: kein Netz, Abzeichen „Aktuell“
#else
        var demo = false;
#endif
        _updateTimer.Tick += (_, _) => _ = CheckUpdate(automatic: true);
        if (demo) UpdateChecked = DateTime.Now;
        else
        {
            _updateTimer.Start();
            _ = CheckUpdate(automatic: true);
        }
#if DEBUG
        if (e.Args.Contains("--demo"))
        {
            Activity.Seen("Pixel 8");
            Activity.Add("alt.zip", Direction.Deleted, 0);
            Activity.Add("Reiseplan.pdf", Direction.ToPhone, 320_000, 320_000).Ended = true;
            Activity.Add("IMG_2041.jpg", Direction.FromPhone, 4_200_000, 4_200_000).Ended = true;
            Activity.Add(L.T("Urlaub-Kroatien.mp4", "Holiday-Croatia.mp4"), Direction.FromPhone, 640_000_000, 412_000_000);
        }
        if (e.Args.Contains("--menu"))
        {
            TrayPane.Pinned = true;
            TrayPane.Toggle<TrayMenu>();
        }
        if (e.Args.Contains("--pair")) _ = PairWindow.Ask("Pixel 8", "471 208", CancellationToken.None); // README-Bild, dieselbe Zahl wie in PhoneShots
        if (e.Args.Contains("--flyout"))
        {
            TrayPane.Pinned = true;
            TrayPane.Toggle<Flyout>();
        }
#endif
        if (!e.Args.Contains("--tray")) ShowSettings();
#if DEBUG
        // README-Bild: Einstellungen so groß wie auf 1280 × 720 bei 150 % (Grenzen wie in SettingsWindow)
        if (e.Args.Contains("--small") && Windows.OfType<SettingsWindow>().FirstOrDefault() is { } small) (small.Width, small.MaxHeight) = (853 - 40, 480 - 40);
#endif
        // Das Update tauscht nur die EXE: ohne Bitte um Neuladen zeigen Startmenü und Taskleiste weiter das alte Symbol
        if (e.Args.Contains("--nach-update"))
            System.Threading.Tasks.Task.Run(() => SHChangeNotify(0x08000000 /* SHCNE_ASSOCCHANGED */, 0, IntPtr.Zero, IntPtr.Zero));
    }

    [System.Runtime.InteropServices.DllImport("shell32.dll")]
    private static extern void SHChangeNotify(int eventId, uint flags, IntPtr item1, IntPtr item2);

    /// <summary>Anderen Air-Ordner gewählt (<see cref="Settings.Choose"/>): speichern und neu beobachten. Lässt es sich nicht speichern, bleibt der alte.</summary>
    public void FolderChanged(string folder)
    {
        var (old, id, mark) = (Settings.Folder, Settings.FolderId, Settings.FolderMark);
        Settings.Choose(folder);
        try
        {
            Settings.Save();
        }
        catch
        {
            lock (Settings.Lock) (Settings.Folder, Settings.FolderId, Settings.FolderMark) = (old, id, mark);
            throw;
        }
        _server?.Watch();
    }

    public void ShowSettings()
    {
        if (_window == null)
        {
            _window = new SettingsWindow();
            _window.Closed += (_, _) => _window = null;
        }
        _window.Show();
        _window.Activate();
    }

    /// <summary>Bei GitHub nachsehen; ist „automatisch“ an, gleich einspielen, sobald nichts übertragen wird.</summary>
    public async Task CheckUpdate(bool automatic = false, int attempt = 0)
    {
        if (Updating) return;
        try
        {
            var r = await AppUpdate.CheckAsync(Http);
            Update = r != null && r.Version > AppUpdate.Running ? r : null;
            UpdateError = null;
        }
        catch (Exception ex)
        {
            Log(ex);
            UpdateError = ex is InvalidOperationException ? ex.Message : L.T("Keine Verbindung zu GitHub", "Can't reach GitHub");
            // Gleich nach dem Anmelden ist das WLAN oft noch nicht da: bald noch einmal statt erst in 6 Stunden
            if (automatic && attempt < Retry.Length) _ = Task.Delay(Retry[attempt]).ContinueWith(_ => Dispatcher.InvokeAsync(() => CheckUpdate(true, attempt + 1)));
        }
        UpdateChecked = DateTime.Now;
        UpdateChanged?.Invoke();
        if (!automatic || Update == null || !Settings.AutoUpdate || Dev) return;
        if (await Quiet()) await InstallUpdate(automatic: true);
    }

    private bool InUse() => Activity.Current() != null || Windows.OfType<Window>().Any(w => w.IsVisible && w is (SettingsWindow or PairWindow or ChangelogWindow));

    private static readonly TimeSpan[] Retry = [TimeSpan.FromMinutes(1), TimeSpan.FromMinutes(5), TimeSpan.FromMinutes(30)];

    /// <summary>Warten, bis 30 s nichts übertragen wird (zwischen zwei Fotos ist immer kurz nichts) und kein Fenster offen ist, z. B. beim Koppeln.</summary>
    /// <returns>Ist „automatisch“ dann noch an?</returns>
    private async Task<bool> Quiet()
    {
        for (int calm = 0, seen = -1; calm < 30;)
        {
            await Task.Delay(1000);
            var moves = Activity.Moves;
            calm = moves == seen && !InUse() ? calm + 1 : 0;
            seen = moves;
        }
        return Settings.AutoUpdate;
    }

    /// <summary>Laden, prüfen, EXE tauschen und neu starten. Schlägt etwas fehl, bleibt die laufende Fassung unverändert.</summary>
    public async Task InstallUpdate(bool automatic = false)
    {
        if (Update is not { } r || Environment.ProcessPath is not { } exe || Updating) return;
        Updating = true;
        UpdateChanged?.Invoke();
        try
        {
            var fresh = await AppUpdate.PrepareAsync(Http, r, exe);
            if (!automatic) for (var i = 0; i < 60 && Activity.Current() != null; i++) await Task.Delay(1000); // von Hand: nur kurz warten, Abgebrochenes geht danach weiter
            else if (InUse() && !await Quiet() || !Settings.AutoUpdate) // beim Laden begann eine Übertragung oder das Koppeln; inzwischen ausgeschaltet
            {
                File.Delete(fresh);
                Updating = false;
                UpdateChanged?.Invoke();
                return;
            }
            AppUpdate.Swap(exe, fresh);
            try
            {
                Process.Start(new ProcessStartInfo(exe, "--tray --nach-update") { UseShellExecute = false });
            }
            catch
            {
                AppUpdate.SwapBack(exe);
                throw;
            }
            Quit();
        }
        catch (Exception ex)
        {
            Log(ex);
            UpdateError = ex is InvalidOperationException ? ex.Message : L.T("Update fehlgeschlagen", "Update failed");
            Updating = false;
            UpdateChanged?.Invoke();
        }
    }

    public void Tell(string text) => _tray?.Tell(text);

    /// <summary>Datei vom Handy ist da (aus dem Server-Thread): als Meldung, mehrere kurz nacheinander zusammen.</summary>
    public void Arrived(string path)
    {
        if (Settings.NotifyArrival) Dispatcher.BeginInvoke(() => _tray?.Arrived(path));
    }

    public void SetSendTo(bool on)
    {
        lock (Settings.Lock) Settings.SendTo = on;
        Settings.Save();
        if (!Dev) SendTo.Apply(on);
    }

    /// <summary>Unerwartete Fehler nach %APPDATA%\Gimbo Air\fehler.log (höchstens etwa 1 MB, dann neu).</summary>
    private static void Log(object error)
    {
        try
        {
            var f = Path.Combine(Settings.Dir, "fehler.log");
            Directory.CreateDirectory(Settings.Dir);
            if (File.Exists(f) && new FileInfo(f).Length > 1 << 20) File.Delete(f);
            File.AppendAllText(f, $"{DateTime.Now:yyyy-MM-dd HH:mm:ss} {error}\n\n");
        }
        catch
        {
            // Protokoll nicht schreibbar: nichts weiter tun
        }
    }

    public void Quit()
    {
        _progress.Stop();
        _updateTimer.Stop();
        _tray?.Dispose();
        _discovery?.Dispose();
        _server?.Dispose();
        _single?.Dispose();
        Shutdown();
    }
}
