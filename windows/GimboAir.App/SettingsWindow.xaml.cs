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
        ShowDevices();
        ShowUpdate();
        App.UpdateChanged += OnUpdateChanged;
        Closed += (_, _) => App.UpdateChanged -= OnUpdateChanged;
        Activated += (_, _) => ShowDevices(); // neu gekoppelt, während das Fenster offen war
    }

    private void OnUpdateChanged() => Dispatcher.BeginInvoke(ShowUpdate);

    /// <summary>Wie in der Gimbo-Familie: Version mit Abzeichen, zuletzt geprüft, ein Knopf, Neuerungen in einer Karte.</summary>
    private void ShowUpdate()
    {
        var current = Environment.ProcessPath is { } exe ? AppUpdate.ExeVersion(exe) : null;
        VersionText.Text = "Gimbo Air " + (current?.ToString(3) ?? "");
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
