using System.Windows;
using System.Windows.Controls;
using System.Windows.Media;
using GimboAir.App.Services;
using Microsoft.Win32;

namespace GimboAir.App;

public partial class SettingsWindow : Window
{
    public SettingsWindow()
    {
        InitializeComponent();
        Heading.Text = L.T("Einstellungen", "Settings");
        FolderTitle.Text = L.T("Ordner", "Folder");
        ChangeFolder.Content = L.T("Ändern", "Change");
        DeviceTitle.Text = L.T("Geräte", "Devices");
        AutostartTitle.Text = L.T("Mit Windows starten", "Start with Windows");
        AutostartSub.Text = L.T("still im Infobereich", "quietly in the tray");
        FolderPath.Text = App.Settings.Folder;
        AutostartBox.IsChecked = Autostart.IsOn;
        ProgressTitle.Text = L.T("Fortschritt anzeigen", "Show progress");
        ProgressSub.Text = L.T("kleines Fenster beim Übertragen", "small window while transferring");
        ProgressBox.IsChecked = App.Settings.ShowProgress;
        UpdateGroup.Text = L.T("PROGRAMM-UPDATE", "PROGRAM UPDATE");
        AutoUpdateTitle.Text = L.T("Updates automatisch einspielen", "Install updates automatically");
        AutoUpdateSub.Text = L.T("nur wenn gerade nichts übertragen wird, danach kurzer Neustart", "only when nothing is transferring, then a quick restart");
        AutoUpdateBox.IsChecked = App.Settings.AutoUpdate;
        ExplorerGroup.Text = "EXPLORER";
        SendToTitle.Text = L.T("Senden an › Gimbo Air", "Send to › Gimbo Air");
        SendToSub.Text = L.T("Rechtsklick auf Dateien oder Ordner kopiert sie in den Air-Ordner", "Right-click files or folders to copy them into the Air folder");
        SendToBox.IsChecked = App.Settings.SendTo;
        AboutText.Text = L.T("Dateien zwischen PC und Handy im eigenen WLAN", "Files between PC and phone over your own Wi-Fi");
        GitHubButton.Content = new StackPanel
        {
            Orientation = Orientation.Horizontal,
            Children =
            {
                new TextBlock { Text = "\uE943", FontFamily = new FontFamily("Segoe Fluent Icons, Segoe MDL2 Assets"), Margin = new Thickness(0, 1, 8, 0), VerticalAlignment = VerticalAlignment.Center },
                new TextBlock { Text = "GitHub" },
            },
        };
        ShowDevices();
        ShowUpdate();
        BuildChangelog();
        MaxHeight = SystemParameters.WorkArea.Height - 40; // aufgeklappter Changelog: lieber blättern als über den Bildschirm hinaus
        App.UpdateChanged += OnUpdateChanged;
        Closed += (_, _) => App.UpdateChanged -= OnUpdateChanged;
        Activated += (_, _) => ShowDevices(); // neu gekoppelt, während das Fenster offen war
    }

    private void OnUpdateChanged() => Dispatcher.BeginInvoke(ShowUpdate);

    /// <summary>Wie in der Gimbo-Familie: Version mit Abzeichen, zuletzt geprüft, ein Knopf, Neuerungen in einer Karte.</summary>
    private void ShowUpdate()
    {
        var current = Environment.ProcessPath is { } exe ? AppUpdate.ExeVersion(exe) : null;
        VersionText.Text = AboutVersion.Text = "Gimbo Air " + (current?.ToString(3) ?? "");
        var (badge, color) = App.Updating ? (L.T("Wird installiert …", "Installing …"), "#7B6CFF")
            : App.Update is { } r ? (L.T($"v{r.VersionText} verfügbar", $"v{r.VersionText} available"), "#4F8CFF")
            : App.UpdateError != null ? (L.T("Prüfung fehlgeschlagen", "Check failed"), "#F08A8A")
            : App.UpdateChecked != null ? (L.T("Aktuell", "Up to date"), "#2BB894") : ("", "#00000000");
        BadgeText.Text = badge;
        var c = (Color)ColorConverter.ConvertFromString(color);
        Badge.Background = new SolidColorBrush(Color.FromArgb(0x26, c.R, c.G, c.B));
        BadgeText.Foreground = new SolidColorBrush(c);
        Badge.Visibility = badge.Length > 0 ? Visibility.Visible : Visibility.Collapsed;
        UpdateSub.Text = App.UpdateError ?? (App.UpdateChecked is { } t ? L.T($"Zuletzt geprüft um {t:t}", $"Last checked at {t:t}") : L.T("Updates kommen von GitHub", "Updates come from GitHub"));
        UpdateButton.Content = App.Update != null ? L.T("Jetzt aktualisieren", "Update now") : L.T("Jetzt prüfen", "Check now");
        UpdateButton.IsEnabled = !App.Updating;
        NotesCard.Visibility = App.Update != null ? Visibility.Visible : Visibility.Collapsed;
        NotesText.Text = App.Update != null ? L.T($"Version {App.Update.VersionText} ist da. Die Neuerungen stehen im Changelog auf GitHub.", $"Version {App.Update.VersionText} is here. What's new is in the changelog on GitHub.") : "";
    }

    /// <summary>Alle Versionen zugeklappt; Klick (oder Leertaste) klappt auf. Version fett, erster Punkt gedämpft als Vorschau.</summary>
    private void BuildChangelog()
    {
        ChangelogTitle.Text = L.T("Was ist neu", "What's new");
        var entries = ChangelogNotes.Load();
        const int shown = 5; // lange Liste: ältere Versionen erst auf Wunsch
        var older = new StackPanel { Visibility = Visibility.Collapsed };
        for (var i = 0; i < entries.Count; i++)
        {
            var e = entries[i];
            var panel = i < shown ? ChangelogPanel : older;
            if (i == 1) panel.Children.Add(new TextBlock { Text = L.T("FRÜHERE VERSIONEN", "EARLIER VERSIONS"), Style = (Style)FindResource("Group"), Margin = new Thickness(6, 10, 0, 2) });

            var body = new StackPanel { Margin = new Thickness(28, 0, 0, 8), Visibility = Visibility.Collapsed };
            foreach (var p in e.Points) body.Children.Add(Line("✓  " + p, 12.5, false));
            if (e.Fixes.Length > 0)
            {
                var head = Line(e.Fixes.Length == 1 ? L.T("1 Fehlerbehebung", "1 bug fix") : L.T($"{e.Fixes.Length} Fehlerbehebungen", $"{e.Fixes.Length} bug fixes"), 12, true);
                head.FontWeight = FontWeights.SemiBold;
                head.Margin = new Thickness(0, 8, 0, 2);
                body.Children.Add(head);
                foreach (var f in e.Fixes) body.Children.Add(Line("•  " + f, 12, true));
            }

            var chevron = new TextBlock { Text = "\uE76C", FontFamily = new FontFamily("Segoe Fluent Icons, Segoe MDL2 Assets"), FontSize = 11, Width = 22, VerticalAlignment = VerticalAlignment.Center };
            var preview = new TextBlock { Text = e.Points.FirstOrDefault() ?? e.Fixes.FirstOrDefault() ?? "", Style = (Style)FindResource("Sub"), Margin = new Thickness(10, 0, 0, 0), VerticalAlignment = VerticalAlignment.Center };
            var header = new DockPanel();
            header.Children.Add(chevron);
            header.Children.Add(new TextBlock { Text = e.Version, FontWeight = FontWeights.Bold, FontSize = 13, VerticalAlignment = VerticalAlignment.Center });
            header.Children.Add(preview);
            var toggle = new Button { Content = header, Style = (Style)FindResource("Link"), HorizontalContentAlignment = HorizontalAlignment.Stretch, Padding = new Thickness(0, 4, 0, 4) };
            toggle.SetResourceReference(ForegroundProperty, "TextFillColorPrimaryBrush");
            System.Windows.Automation.AutomationProperties.SetName(toggle, e.Version);
            toggle.Click += (_, _) =>
            {
                var open = body.Visibility != Visibility.Visible;
                body.Visibility = open ? Visibility.Visible : Visibility.Collapsed;
                preview.Visibility = open ? Visibility.Collapsed : Visibility.Visible;
                chevron.Text = open ? "\uE70D" : "\uE76C";
            };
            panel.Children.Add(toggle);
            panel.Children.Add(body);
        }
        var hidden = entries.Count - shown;
        if (hidden > 0)
        {
            string More() => hidden == 1 ? L.T("1 ältere Version anzeigen", "Show 1 older version") : L.T($"{hidden} ältere Versionen anzeigen", $"Show {hidden} older versions");
            var more = new Button { Content = More(), Style = (Style)FindResource("Link"), HorizontalAlignment = HorizontalAlignment.Left, Margin = new Thickness(4, 4, 0, 0), FontWeight = FontWeights.SemiBold };
            more.Click += (_, _) =>
            {
                var open = older.Visibility != Visibility.Visible;
                older.Visibility = open ? Visibility.Visible : Visibility.Collapsed;
                more.Content = open ? L.T("Weniger anzeigen", "Show less") : More();
            };
            ChangelogPanel.Children.Add(older);
            ChangelogPanel.Children.Add(more);
        }
        if (entries.Count == 0) ChangelogTitle.Visibility = Visibility.Collapsed;
    }

    private TextBlock Line(string text, double size, bool muted)
    {
        var t = new TextBlock { Text = text, FontSize = size, TextWrapping = TextWrapping.Wrap, Margin = new Thickness(0, 2, 0, 2) };
        t.SetResourceReference(TextBlock.ForegroundProperty, muted ? "TextFillColorSecondaryBrush" : "TextFillColorPrimaryBrush");
        return t;
    }

    private void OnGitHub(object sender, RoutedEventArgs e) =>
        System.Diagnostics.Process.Start(new System.Diagnostics.ProcessStartInfo("https://github.com/Hiarni/Gimbo-Air") { UseShellExecute = true });

    private async void OnUpdate(object sender, RoutedEventArgs e)
    {
        UpdateButton.IsEnabled = false;
        if (App.Update != null) await App.Me.InstallUpdate();
        else await App.Me.CheckUpdate();
        ShowUpdate();
    }

    private void OnAutoUpdate(object sender, RoutedEventArgs e)
    {
        lock (Settings.Lock) App.Settings.AutoUpdate = AutoUpdateBox.IsChecked == true;
        App.Settings.Save();
    }

    private void OnSendTo(object sender, RoutedEventArgs e) => App.Me.SetSendTo(SendToBox.IsChecked == true);

    private void ShowDevices()
    {
        DeviceList.Children.Clear();
        Device[] list;
        lock (Settings.Lock) list = [.. App.Settings.Devices];
        if (list.Length == 0)
        {
            DeviceList.Children.Add(new TextBlock
            {
                Text = L.T("Noch kein Handy gekoppelt. Am Handy Gimbo Air öffnen und „PC suchen“ tippen.",
                    "No phone paired yet. Open Gimbo Air on your phone and tap “Find PC”."),
                Style = (Style)FindResource("Sub"),
                TextWrapping = TextWrapping.Wrap,
                TextTrimming = TextTrimming.None,
            });
            return;
        }
        foreach (var d in list)
        {
            var row = new DockPanel { Margin = new Thickness(0, 8, 0, 0) };
            var btn = new Button { Content = L.T("Entkoppeln", "Unpair"), VerticalAlignment = VerticalAlignment.Center };
            btn.Click += (_, _) =>
            {
                lock (Settings.Lock) App.Settings.Devices.Remove(d);
                App.Settings.Save();
                ShowDevices();
            };
            DockPanel.SetDock(btn, Dock.Right);
            row.Children.Add(btn);
            var text = new StackPanel { VerticalAlignment = VerticalAlignment.Center, Margin = new Thickness(0, 0, 12, 0) };
            text.Children.Add(new TextBlock { Text = d.Name, FontSize = 13 });
            var seen = d.LastSeen is { } t ? L.T($" · zuletzt {t:g}", $" · last seen {t:g}") : "";
            text.Children.Add(new TextBlock { Text = L.T($"gekoppelt seit {d.Paired:d}", $"paired since {d.Paired:d}") + seen, Style = (Style)FindResource("Sub") });
            row.Children.Add(text);
            DeviceList.Children.Add(row);
        }
    }

    private void OnChangeFolder(object sender, RoutedEventArgs e)
    {
        var dlg = new OpenFolderDialog { InitialDirectory = App.Settings.Folder, Title = L.T("Air-Ordner wählen", "Choose Air folder") };
        if (dlg.ShowDialog(this) != true) return;
        App.Me.FolderChanged(dlg.FolderName);
        FolderPath.Text = dlg.FolderName;
    }

    private void OnProgress(object sender, RoutedEventArgs e)
    {
        lock (Settings.Lock) App.Settings.ShowProgress = ProgressBox.IsChecked == true;
        App.Settings.Save();
    }

    private void OnAutostart(object sender, RoutedEventArgs e) => Autostart.Set(AutostartBox.IsChecked == true, minimized: true);
}
