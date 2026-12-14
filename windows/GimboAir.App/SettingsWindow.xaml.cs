using System.Windows;
using System.Windows.Controls;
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
        ShowDevices();
        Activated += (_, _) => ShowDevices(); // neu gekoppelt, während das Fenster offen war
    }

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
