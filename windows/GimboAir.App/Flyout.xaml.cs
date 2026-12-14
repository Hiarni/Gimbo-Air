using System.Windows;
using System.Windows.Controls;
using System.Windows.Media;
using System.Windows.Threading;
using GimboAir.App.Services;

namespace GimboAir.App;

/// <summary>Klick aufs Tray-Symbol: Gerät, Ordner, was gerade läuft. Schließt sich, sobald woanders hingeklickt wird.</summary>
public partial class Flyout : Window
{
    private static Flyout? _open;
    private static DateTime _closedAt;
    internal static bool Pinned; // nur beim Entwickeln (--flyout): offen lassen, damit man es ansehen kann
    private readonly DispatcherTimer _timer = new() { Interval = TimeSpan.FromMilliseconds(500) };

    private Flyout()
    {
        InitializeComponent();
        OpenFolder.Content = L.T("Öffnen", "Open");
        SettingsButton.Content = L.T("Einstellungen", "Settings");
        QuitButton.Content = L.T("Beenden", "Quit");
        Run.ToolTip = L.T("Abgleich ein oder angehalten", "Sync on or paused");
        _timer.Tick += (_, _) => Refresh();
        Refresh();
        _ = Task.Run(CountFolder);
        Deactivated += (_, _) =>
        {
            if (!Pinned) Close();
        };
        Closed += (_, _) =>
        {
            _timer.Stop();
            _open = null;
            _closedAt = DateTime.UtcNow;
        };
        Loaded += (_, _) =>
        {
            var area = SystemParameters.WorkArea; // über der Taskleiste, rechts unten wie die Windows-Flyouts
            Left = area.Right - ActualWidth - 12;
            Top = area.Bottom - ActualHeight - 12;
            _timer.Start();
        };
    }

    public static void Toggle()
    {
        if (_open != null)
        {
            _open.Close();
            return;
        }
        // Der Klick aufs Symbol hat es eben schon durch Fokusverlust geschlossen: nicht gleich wieder öffnen
        if (DateTime.UtcNow - _closedAt < TimeSpan.FromMilliseconds(400)) return;
        _open = new Flyout();
        _open.Show();
        _open.Activate();
    }

    private void Refresh()
    {
        var s = App.Settings;
        Run.IsChecked = !s.Paused;
        DeviceName.Text = Activity.LastDevice ?? (s.Devices.Count > 0 ? s.Devices[0].Name : L.T("Kein Handy gekoppelt", "No phone paired"));
        var recent = Activity.LastSeen is { } t && DateTime.Now - t < TimeSpan.FromMinutes(1);
        DeviceState.Text = s.Paused ? L.T("angehalten", "paused")
            : recent ? L.T("verbunden", "connected")
            : Activity.LastSeen is { } seen ? L.T($"zuletzt {seen:t}", $"last seen {seen:t}")
            : s.Devices.Count > 0 ? L.T("wartet auf das Handy", "waiting for the phone")
            : L.T("am Handy „PC suchen“ tippen", "tap “Find PC” on the phone");
        Dot.Fill = new SolidColorBrush(s.Paused ? Color.FromRgb(0xE0, 0xA0, 0x30) : recent ? Color.FromRgb(0x3D, 0xDC, 0xB4) : Colors.Gray);
        FolderPath.Text = s.Folder;

        Transfers.Children.Clear();
        foreach (var x in Activity.Recent(3))
        {
            var row = new DockPanel();
            var (glyph, what) = x.Dir switch
            {
                Direction.FromPhone => ("", L.T("vom Handy", "from phone")),
                Direction.ToPhone => ("", L.T("zum Handy", "to phone")),
                _ => ("", L.T("gelöscht · im Papierkorb", "deleted · in recycle bin")),
            };
            row.Children.Add(new TextBlock { Text = glyph, Style = (Style)FindResource("Glyph"), FontSize = 16, Margin = new Thickness(0, 0, 12, 0) });
            var text = new StackPanel();
            text.Children.Add(new TextBlock { Text = x.Name, Style = (Style)FindResource("Title"), FontSize = 12.5 });
            var done = Interlocked.Read(ref x.Done);
            var running = x.Total > 0 && done < x.Total;
            text.Children.Add(new TextBlock { Text = running ? $"{what} · {done * 100 / x.Total} %" : $"{what} · {x.Time:t}", Style = (Style)FindResource("Sub") });
            if (running) text.Children.Add(new ProgressBar { Value = done * 100.0 / x.Total, Height = 3, Margin = new Thickness(0, 4, 0, 0) });
            row.Children.Add(text);
            Transfers.Children.Add(new Border
            {
                BorderThickness = new Thickness(0, 1, 0, 0),
                BorderBrush = (Brush)FindResource("CardStrokeColorDefaultBrush"),
                Padding = new Thickness(16, 8, 16, 8),
                Child = row,
            });
        }
    }

    private void CountFolder()
    {
        string info;
        try
        {
            var files = new DirectoryInfo(App.Settings.Folder).EnumerateFiles("*", new EnumerationOptions { RecurseSubdirectories = true, IgnoreInaccessible = true })
                .Where(f => !SafePath.Ignored(f.Name)).ToList();
            var n = files.Count;
            info = L.T($"{n:N0} {(n == 1 ? "Datei" : "Dateien")}", $"{n:N0} {(n == 1 ? "file" : "files")}") + $" · {Size(files.Sum(f => f.Length))}";
        }
        catch
        {
            info = L.T("Ordner nicht erreichbar", "Folder not reachable");
        }
        Dispatcher.Invoke(() => FolderInfo.Text = info);
    }

    private static string Size(long b) => b switch
    {
        < 1 << 20 => $"{b / 1024.0:0} KB",
        < 1 << 30 => $"{b / 1048576.0:0.0} MB",
        _ => $"{b / 1073741824.0:0.0} GB",
    };

    private void OnRun(object sender, RoutedEventArgs e)
    {
        lock (Settings.Lock) App.Settings.Paused = Run.IsChecked != true;
        App.Settings.Save();
        Refresh();
    }

    private void OnOpenFolder(object sender, RoutedEventArgs e) => Tray.OpenFolder();

    private void OnSettings(object sender, RoutedEventArgs e)
    {
        Close();
        App.Me.ShowSettings();
    }

    private void OnQuit(object sender, RoutedEventArgs e) => App.Me.Quit();
}
