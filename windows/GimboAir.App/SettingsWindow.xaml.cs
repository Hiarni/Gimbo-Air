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
        CameraTitle.Text = L.T("Kamera-Uploads vom Handy", "Camera uploads from the phone");
        CameraPath.Text = App.Settings.CameraFolder;
        ChangeCamera.Content = L.T("Ändern", "Change");
        AutostartBox.IsChecked = Autostart.IsOn;
        ProgressTitle.Text = L.T("Fortschritt anzeigen", "Show progress");
        ProgressSub.Text = L.T("kleines Fenster beim Übertragen", "small window while transferring");
        ProgressBox.IsChecked = App.Settings.ShowProgress;
        ArrivalTitle.Text = L.T("Meldung bei neuen Dateien", "Notify on new files");
        ArrivalSub.Text = L.T("kurz unten rechts, wenn etwas vom Handy da ist; Klick zeigt es", "briefly when something arrives from the phone; click shows it");
        ArrivalBox.IsChecked = App.Settings.NotifyArrival;
        HistoryTitle.Text = L.T("Verlauf führen", "Keep history");
        HistorySub.Text = L.T("letzte Übertragungen am Symbol; aus löscht die Liste", "latest transfers at the icon; off clears the list");
        HistoryBox.IsChecked = App.Settings.KeepHistory;
        FolderGroup.Text = L.T("ORDNER UND GERÄTE", "FOLDERS AND DEVICES");
        BehaviorGroup.Text = L.T("VERHALTEN", "BEHAVIOUR");
        BinGroup.Text = L.T("PAPIERKORB", "RECYCLE BIN");
        BinTitle.Text = L.T("Papierkorb von Gimbo Air", "Gimbo Air recycle bin");
        BinOpen.Content = L.T("Öffnen", "Open");
        BinEmpty.Content = L.T("Leeren", "Empty");
        BinDaysTitle.Text = L.T("Aufbewahren", "Keep");
        foreach (var d in Recycle.Steps) BinDaysBox.Items.Add(new ComboBoxItem { Content = DaysText(d), Tag = d });
        BinDaysBox.SelectedIndex = Math.Max(0, Array.IndexOf(Recycle.Steps, Recycle.Days));
        ShowBin();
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
        Width = Math.Min(Width, SystemParameters.WorkArea.Width - 40); // z. B. 1920 × 1080 bei 200 %: 960 breit
        MaxHeight = SystemParameters.WorkArea.Height - 40; // kleiner Bildschirm: lieber blättern als darüber hinaus
        App.UpdateChanged += OnUpdateChanged;
        Closed += (_, _) => App.UpdateChanged -= OnUpdateChanged;
        Activated += (_, _) => ShowDevices(); // neu gekoppelt, während das Fenster offen war
    }

    private void OnUpdateChanged() => Dispatcher.BeginInvoke(ShowUpdate);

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

    /// <summary>Nur die neueste Version hier; alle in einem eigenen Fenster, damit die Einstellungen nicht mit jeder Version wachsen.</summary>
    private void BuildChangelog()
    {
        ChangelogTitle.Text = L.T("Was ist neu", "What's new");
        var entries = ChangelogNotes.Load();
        if (entries.Count == 0)
        {
            ChangelogTitle.Visibility = Visibility.Collapsed;
            return;
        }
        ChangelogPanel.Children.Add(ChangelogWindow.Accordion(entries.Take(1)));
        if (entries.Count < 2) return;
        var all = new Button
        {
            Content = L.T($"Alle {entries.Count} Versionen anzeigen …", $"Show all {entries.Count} versions …"),
            Style = (Style)FindResource("Link"), HorizontalAlignment = HorizontalAlignment.Left, Margin = new Thickness(4, 4, 0, 0), FontWeight = FontWeights.SemiBold,
        };
        all.Click += (_, _) => new ChangelogWindow(entries) { Owner = this }.Show();
        ChangelogPanel.Children.Add(all);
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

    private void OnHistory(object sender, RoutedEventArgs e)
    {
        lock (Settings.Lock) App.Settings.KeepHistory = HistoryBox.IsChecked == true;
        App.Settings.Save();
        if (!App.Settings.KeepHistory) Activity.Clear();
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

    /// <summary>Windows wirft bei einem Netzpfad, der gerade nicht da ist: dann an der gewohnten Stelle öffnen.</summary>
    private static string Start(string folder)
    {
        var there = Task.Run(() => Directory.Exists(folder)); // ausgeschaltetes NAS: Windows braucht dafür viele Sekunden, so lange hinge das Fenster
        return there.Wait(1500) && there.Result ? folder : "";
    }

    private void OnChangeFolder(object sender, RoutedEventArgs e)
    {
        var dlg = new OpenFolderDialog { InitialDirectory = Start(App.Settings.Folder), Title = L.T("Air-Ordner wählen", "Choose Air folder") };
        if (dlg.ShowDialog(this) != true) return;
        if (SafePath.Overlap(dlg.FolderName, App.Settings.CameraFolder))
        {
            MessageBox.Show(this, L.T("Der Air-Ordner darf den Kamera-Ordner nicht enthalten (und umgekehrt), sonst kämen die Fotos zurück aufs Handy. Erst den Kamera-Ordner woanders hinlegen.",
                "The Air folder must not contain the camera folder (or the other way round), or the photos would come back to the phone. Move the camera folder first."), "Gimbo Air");
            return;
        }
        App.Me.FolderChanged(dlg.FolderName);
        FolderPath.Text = dlg.FolderName;
    }

    private void OnChangeCamera(object sender, RoutedEventArgs e)
    {
        var dlg = new OpenFolderDialog { InitialDirectory = Start(App.Settings.CameraFolder), Title = L.T("Ordner für Kamera-Uploads wählen", "Choose folder for camera uploads") };
        if (dlg.ShowDialog(this) != true) return;
        // Im Air-Ordner käme jedes Foto als Kopie zurück aufs Handy
        if (SafePath.Overlap(App.Settings.Folder, dlg.FolderName))
        {
            MessageBox.Show(this, L.T("Der Kamera-Ordner darf nicht im Air-Ordner liegen (und umgekehrt), sonst kämen die Fotos zurück aufs Handy.",
                "The camera folder must not be inside the Air folder (or the other way round), or the photos would come back to the phone."), "Gimbo Air");
            return;
        }
        lock (Settings.Lock) App.Settings.CameraFolder = dlg.FolderName;
        App.Settings.Save();
        CameraPath.Text = dlg.FolderName;
    }

    private void OnProgress(object sender, RoutedEventArgs e)
    {
        lock (Settings.Lock) App.Settings.ShowProgress = ProgressBox.IsChecked == true;
        App.Settings.Save();
    }

    private void OnArrival(object sender, RoutedEventArgs e)
    {
        lock (Settings.Lock) App.Settings.NotifyArrival = ArrivalBox.IsChecked == true;
        App.Settings.Save();
    }

    private void OnAutostart(object sender, RoutedEventArgs e) => Autostart.Set(AutostartBox.IsChecked == true, minimized: true);

    private static string DaysText(int d) => d switch
    {
        0 => L.T("Sofort löschen", "Delete right away"),
        1 => L.T("1 Tag", "1 day"),
        365 => L.T("1 Jahr", "1 year"),
        _ => L.T($"{d} Tage", $"{d} days"),
    };

    private string[] BinRoots => [App.Settings.Folder, App.Settings.CameraFolder];

    /// <summary>Inhalt des eigenen Papierkorbs; der Windows-Papierkorb gehört Windows.</summary>
    private async void ShowBin()
    {
        var d = Recycle.Days;
        BinDaysSub.Text = d == 0
            ? L.T("Gelöschtes ist sofort endgültig weg, auch auf USB-Sticks", "Deleted files are gone for good right away, also on USB sticks")
            : L.T($"Gelöschtes bleibt {DaysText(d)}, dann ist es endgültig weg", $"Deleted files stay {DaysText(d)}, then they're gone for good");
        BinEmpty.IsEnabled = BinOpen.IsEnabled = false;
        var roots = BinRoots;
        var (n, bytes) = await Task.Run(() => Recycle.Stats(roots)); // Netzlaufwerk nicht da: Windows wartet lange, das Fenster nicht
        _binned = n;
        BinSub.Text = (n == 0 ? L.T("Leer", "Empty") : L.T($"{n} {(n == 1 ? "Datei" : "Dateien")} · {Activity.Size(bytes)}", $"{n} {(n == 1 ? "file" : "files")} · {Activity.Size(bytes)}"))
            + L.T(" · für USB-Sticks, Netzlaufwerke und sehr große Dateien, sonst der Windows-Papierkorb",
                  " · for USB sticks, network drives and very large files, otherwise the Windows recycle bin");
        BinEmpty.IsEnabled = n > 0;
        BinOpen.IsEnabled = n > 0;
    }

    private int _binned;

    private void OnBinDays(object sender, SelectionChangedEventArgs e)
    {
        if (BinDaysBox.SelectedItem is not ComboBoxItem { Tag: int d } || d == Recycle.Days) return;
        Recycle.Days = d; // gilt ab dem nächsten Aufräumen (stündlich): ein versehentlicher Klick löscht nicht sofort
        App.Settings.BinDays = d;
        App.Settings.Save();
        ShowBin();
    }

    private void OnBinOpen(object sender, RoutedEventArgs e)
    {
        var bin = BinRoots.Select(r => Path.Combine(r, Recycle.OwnBin)).FirstOrDefault(Directory.Exists);
        if (bin != null) System.Diagnostics.Process.Start("explorer.exe", $"\"{bin}\"");
    }

    private async void OnBinEmpty(object sender, RoutedEventArgs e)
    {
        var n = _binned;
        if (MessageBox.Show(this, L.T($"{n} {(n == 1 ? "Datei" : "Dateien")} endgültig löschen? Das lässt sich nicht rückgängig machen.", $"Delete {n} {(n == 1 ? "file" : "files")} for good? This can't be undone."),
                "Gimbo Air", MessageBoxButton.YesNo, MessageBoxImage.Warning, MessageBoxResult.No) != MessageBoxResult.Yes) return;
        var roots = BinRoots;
        BinEmpty.IsEnabled = false;
        await Task.Run(() => Recycle.Empty(roots));
        ShowBin();
    }
}
