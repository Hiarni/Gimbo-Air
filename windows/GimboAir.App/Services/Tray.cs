using System.Diagnostics;
using System.Drawing;
using System.Drawing.Drawing2D;
using System.Windows;
using Forms = System.Windows.Forms;

namespace GimboAir.App.Services;

public sealed class Tray : IDisposable
{
    private readonly Forms.NotifyIcon _icon;
    private readonly System.Windows.Threading.DispatcherTimer _tip = new() { Interval = TimeSpan.FromSeconds(2) };
    private readonly System.Windows.Threading.DispatcherTimer _arrive = new() { Interval = TimeSpan.FromSeconds(2.5) };
    private readonly List<string> _arrived = [];
    private string? _open; // was ein Klick auf die letzte Meldung im Explorer zeigt

    /// <summary>Symbol je Zustand: nichts, verbunden (Minze), überträgt (Blau), angehalten (Bernstein).</summary>
    private readonly Icon[] _states;
    private int _state;

    public Tray()
    {
        var stream = Application.GetResourceStream(new Uri("pack://application:,,,/Assets/GimboAir.ico"))?.Stream;
        var icon = stream != null ? new Icon(stream, Forms.SystemInformation.SmallIconSize) : SystemIcons.Application;
        _states = [icon, Dot(icon, Color.FromArgb(0x3D, 0xDC, 0xB4)), Dot(icon, Color.FromArgb(0x4F, 0x8C, 0xFF)), Dot(icon, Color.FromArgb(0xE0, 0xA0, 0x30))];
        _icon = new Forms.NotifyIcon { Icon = icon, Text = "Gimbo Air", Visible = true };
        _icon.BalloonTipClicked += (_, _) =>
        {
            if (_open != null) Process.Start("explorer.exe", $"/select,\"{_open}\"");
        };
        _arrive.Tick += (_, _) => ShowArrived();
        _icon.MouseClick += (_, e) =>
        {
            if (e.Button == Forms.MouseButtons.Left) TrayPane.Toggle<Flyout>();
            else if (e.Button == Forms.MouseButtons.Right) TrayPane.Toggle<TrayMenu>();
        };
        _tip.Tick += (_, _) => SetTip();
        _tip.Start();
    }

    private void SetTip()
    {
        var s = App.Settings.Paused ? 3 : Activity.Current() != null ? 2 : Activity.LastSeen is { } at && DateTime.Now - at < TimeSpan.FromMinutes(5) ? 1 : 0;
        if (s != _state) _icon.Icon = _states[_state = s];
        var t = "Gimbo Air" + (App.Settings.Paused ? L.T(" · angehalten", " · paused")
            : Activity.LastDevice is { } d && Activity.LastSeen is { } seen ? $" · {d} · {seen:t}" : "")
            + (App.Update is { } u ? L.T($" · Update {u.VersionText} da", $" · update {u.VersionText} available") : "");
        _icon.Text = t.Length > 127 ? t[..127] : t;
    }

    public void Tell(string text)
    {
        _open = null;
        _icon.ShowBalloonTip(5000, "Gimbo Air", text, Forms.ToolTipIcon.None);
    }

    /// <summary>Erst nach 2,5 s Ruhe melden: ein ganzer Schwung Fotos wird eine Meldung.</summary>
    public void Arrived(string path)
    {
        _arrived.Add(path);
        _arrive.Stop();
        _arrive.Start();
    }

    private void ShowArrived()
    {
        if (Activity.Current() != null) return; // läuft noch eine Datei: weiter warten, damit viele große Videos eine Meldung werden
        _arrive.Stop();
        if (_arrived.Count == 0) return;
        var n = _arrived.Count;
        _open = _arrived[^1];
        _arrived.Clear();
        var text = n == 1 ? L.T($"{Path.GetFileName(_open)} ist angekommen. Klick zeigt die Datei.", $"{Path.GetFileName(_open)} has arrived. Click to show it.")
            : L.T($"{n} Dateien vom Handy sind angekommen. Klick zeigt sie.", $"{n} files from the phone have arrived. Click to show them.");
        _icon.ShowBalloonTip(5000, "Gimbo Air", text, Forms.ToolTipIcon.None);
    }

    private static Icon Dot(Icon icon, Color c)
    {
        using var bmp = icon.ToBitmap();
        using (var g = Graphics.FromImage(bmp))
        {
            g.SmoothingMode = SmoothingMode.AntiAlias;
            var d = bmp.Width * 0.46f;
            var x = bmp.Width - d;
            var y = bmp.Height - d;
            using var ring = new SolidBrush(Color.FromArgb(28, 28, 32));
            using var fill = new SolidBrush(c);
            g.FillEllipse(ring, x - 1, y - 1, d + 1, d + 1);
            g.FillEllipse(fill, x, y, d - 1, d - 1);
        }
        return Icon.FromHandle(bmp.GetHicon()); // shortcut: drei Symbol-Handles leben bis zum Programmende, einmal erzeugt
    }

    public static void OpenFolder()
    {
        if (Directory.Exists(App.Settings.Folder)) Process.Start(new ProcessStartInfo(App.Settings.Folder) { UseShellExecute = true });
        else TellMissing(App.Settings.Folder);
    }

    /// <summary>Fehlenden Air-Ordner nie leer anlegen: das Handy hielte alles darin für gelöscht.</summary>
    public static void TellMissing(string folder) => System.Windows.MessageBox.Show(
        L.T($"Der Air-Ordner ist nicht da:\n{folder}\n\nLaufwerk anstecken oder in den Einstellungen einen anderen Ordner wählen.",
            $"The Air folder is missing:\n{folder}\n\nConnect the drive or choose another folder in the settings."), "Gimbo Air");

    public void Dispose()
    {
        _tip.Stop();
        _arrive.Stop();
        _icon.Visible = false;
        _icon.Dispose();
    }
}
