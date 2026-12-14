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
#if DEBUG
        // README-Bilder in beiden Sprachen (vor dem ersten L.T)
        if (e.Args.Contains("--en")) System.Globalization.CultureInfo.CurrentUICulture = new("en-US");
#endif
        SafePath.SelfCheck();
        _single = new SingleInstance();
        if (!_single.IsFirst)
        {
            _single.SignalFirst();
            Shutdown();
            return;
        }
        _single.OnShow(() => Dispatcher.Invoke(ShowSettings));
        Settings = Settings.Load();
        try
        {
            Directory.CreateDirectory(Settings.Folder);
        }
        catch
        {
            // Laufwerk fehlt gerade: der Server meldet es dem Handy, die Einstellungen zeigen den Ordner trotzdem
        }
        var cert = Cert.LoadOrCreate();
        _server = new Server(cert, (name, code) => Dispatcher.InvokeAsync(() => PairWindow.Ask(name, code)).Task.Unwrap());
        _discovery = new Discovery(_server.Port, Cert.Fingerprint(cert));
        _tray = new Tray();
        _progress.Tick += (_, _) => ProgressToast.Tick();
        _progress.Start();
#if DEBUG
        if (e.Args.Contains("--demo")) // Beispiel-Übertragungen für Bilder und zum Ansehen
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
        if (e.Args.Contains("--flyout"))
        {
            TrayPane.Pinned = true; // nur zum Ansehen beim Entwickeln
            TrayPane.Toggle<Flyout>();
        }
#endif
        if (!e.Args.Contains("--tray")) ShowSettings();
    }

    /// <summary>Nach einem Ordnerwechsel: neue Ordner-Kennung (das Handy führt zusammen statt zu löschen) und neu beobachten.</summary>
    public void FolderChanged(string folder)
    {
        lock (Settings.Lock)
        {
            Settings.Folder = folder;
            Settings.FolderId = Guid.NewGuid().ToString("N");
        }
        Settings.Save();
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
        _tray?.Dispose();
        _discovery?.Dispose();
        _server?.Dispose();
        _single?.Dispose();
        Shutdown();
    }
}
