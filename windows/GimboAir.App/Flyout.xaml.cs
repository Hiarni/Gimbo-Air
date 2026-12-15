using System.Windows;
using System.Windows.Controls;
using System.Windows.Media;
using System.Windows.Threading;
using GimboAir.App.Services;

namespace GimboAir.App;

/// <summary>Klick aufs Tray-Symbol: Gerät, was gerade läuft, die letzten Übertragungen, Ordner. Schließt sich, sobald woanders hingeklickt wird.</summary>
public partial class Flyout : TrayPane
{
    private readonly DispatcherTimer _timer = new() { Interval = TimeSpan.FromMilliseconds(500) };

    public Flyout()
    {
        InitializeComponent();
        OpenFolder.Content = L.T("Öffnen", "Open");
        SettingsButton.Content = IconText("", L.T("Einstellungen", "Settings"));
        QuitButton.Content = IconText("", L.T("Beenden", "Quit"));
        RecentTitle.Text = L.T("ZULETZT", "RECENT");
        ClearButton.Content = L.T("Verlauf leeren", "Clear history");
        Run.ToolTip = L.T("Abgleich ein oder angehalten", "Sync on or paused");
        SetBubble(FolderIcon, "", Sky);
        _timer.Tick += (_, _) => Refresh();
        Refresh();
        _ = Task.Run(CountFolder);
        Closed += (_, _) => _timer.Stop();
        Loaded += (_, _) =>
        {
            PlaceBottomRight();
            _timer.Start();
        };
        SizeChanged += (_, _) => PlaceBottomRight(); // Übertragung beginnt oder endet: Höhe ändert sich, unten bleiben
    }

    private void OnUpdateHint(object sender, RoutedEventArgs e) => _ = App.Me.InstallUpdate();

    private void Refresh()
    {
        var s = App.Settings;
        Run.IsChecked = !s.Paused;
        DeviceName.Text = PhoneName();
        var (state, dot) = State();
        DeviceState.Text = state;
        Dot.Fill = new SolidColorBrush(dot);
        FolderPath.Text = s.Folder;
        // Update da: hier zeigen, auch wenn es sich gleich selbst einspielt (wartet z. B. auf das Ende einer Übertragung)
        UpdateHint.Visibility = App.Update != null ? Visibility.Visible : Visibility.Collapsed;
        UpdateHint.IsEnabled = !App.Updating;
        if (App.Update is { } u) UpdateHint.Content = App.Updating ? L.T("Update wird installiert …", "Installing update …") : L.T($"Update {u.VersionText} installieren", $"Install update {u.VersionText}");

        var now = Activity.Current();
        NowCard.Visibility = now != null ? Visibility.Visible : Visibility.Collapsed;
        if (now != null)
        {
            var (glyph, color, what) = Look(now.Dir);
            SetBubble(NowIcon, glyph, color);
            NowName.Text = now.Name;
            NowInfo.Text = $"{what} · {now.Percent:0} %" + (now.BytesPerSecond > 0 ? $" · {Activity.Size(now.BytesPerSecond)}/s" : "");
            SetBar(NowBar, now.Percent);
        }

        Transfers.Children.Clear();
        var done = s.KeepHistory ? Activity.Recent(8).Where(x => !x.Running).Take(3).ToArray() : [];
        RecentHead.Visibility = done.Length > 0 ? Visibility.Visible : Visibility.Collapsed;
        foreach (var x in done)
        {
            var (glyph, color, what) = Look(x.Dir);
            var icon = new Border { Style = (Style)FindResource("Bubble"), Width = 28, Height = 28, CornerRadius = new CornerRadius(14) };
            SetBubble(icon, glyph, color);
            var row = new DockPanel { Margin = new Thickness(16, 4, 16, 4) };
            row.Children.Add(icon);
            var text = new StackPanel { VerticalAlignment = VerticalAlignment.Center };
            text.Children.Add(new TextBlock { Text = x.Name, Style = (Style)FindResource("Title"), FontSize = 12.5 });
            var broken = x.Total > 0 && Interlocked.Read(ref x.Done) < x.Total;
            text.Children.Add(new TextBlock { Text = $"{what} · {(broken ? L.T("unterbrochen", "interrupted") : x.Time.ToString("t"))}", Style = (Style)FindResource("Sub") });
            row.Children.Add(text);
            Transfers.Children.Add(row);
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
            info = L.T($"{n:N0} {(n == 1 ? "Datei" : "Dateien")}", $"{n:N0} {(n == 1 ? "file" : "files")}") + $" · {Activity.Size(files.Sum(f => f.Length))}";
        }
        catch
        {
            info = L.T("Ordner nicht erreichbar", "Folder not reachable");
        }
        Dispatcher.Invoke(() => FolderInfo.Text = info);
    }

    private void OnRun(object sender, RoutedEventArgs e)
    {
        lock (Settings.Lock) App.Settings.Paused = Run.IsChecked != true;
        App.Settings.Save();
        Refresh();
    }

    private void OnClear(object sender, RoutedEventArgs e)
    {
        Activity.Clear();
        Refresh();
    }

    private void OnOpenFolder(object sender, RoutedEventArgs e) => Tray.OpenFolder();

    private void OnSettings(object sender, RoutedEventArgs e)
    {
        CloseOnce();
        App.Me.ShowSettings();
    }

    private void OnQuit(object sender, RoutedEventArgs e) => App.Me.Quit();
}
