using System.Windows;
using GimboAir.App.Services;

namespace GimboAir.App;

/// <summary>Läuft still im Infobereich: wartet auf das Handy, antwortet im WLAN, Fenster nur für Flyout, Einstellungen und Koppeln.</summary>
public partial class App : Application
{
    private SingleInstance? _single;
    private Tray? _tray;
    private SettingsWindow? _window;
    private Server? _server;
    private Discovery? _discovery;

    public static Settings Settings { get; private set; } = new();

    public static App Me => (App)Current;

    protected override void OnStartup(StartupEventArgs e)
    {
        base.OnStartup(e);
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
        _tray = new Tray(ShowSettings, Quit);
#if DEBUG
        if (e.Args.Contains("--flyout"))
        {
            Flyout.Pinned = true; // nur zum Ansehen beim Entwickeln
            Flyout.Toggle();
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

    public void Quit()
    {
        _tray?.Dispose();
        _discovery?.Dispose();
        _server?.Dispose();
        _single?.Dispose();
        Shutdown();
    }
}
