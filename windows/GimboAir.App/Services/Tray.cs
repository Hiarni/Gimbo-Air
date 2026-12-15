using System.Diagnostics;
using System.Windows;
using Forms = System.Windows.Forms;

namespace GimboAir.App.Services;

/// <summary>Symbol im Infobereich: Klick öffnet das Flyout, Rechtsklick das Menü (beides eigene Fenster im Air-Stil), beim Überfahren der Zustand.</summary>
public sealed class Tray : IDisposable
{
    private readonly Forms.NotifyIcon _icon;
    private readonly System.Windows.Threading.DispatcherTimer _tip = new() { Interval = TimeSpan.FromSeconds(5) };

    public Tray()
    {
        var stream = Application.GetResourceStream(new Uri("pack://application:,,,/Assets/GimboAir.ico"))?.Stream;
        _icon = new Forms.NotifyIcon
        {
            Icon = stream != null ? new System.Drawing.Icon(stream, Forms.SystemInformation.SmallIconSize) : System.Drawing.SystemIcons.Application,
            Text = "Gimbo Air",
            Visible = true,
        };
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
        var t = "Gimbo Air" + (App.Settings.Paused ? L.T(" · angehalten", " · paused")
            : Activity.LastDevice is { } d && Activity.LastSeen is { } seen ? $" · {d} · {seen:t}" : "")
            + (App.Update is { } u ? L.T($" · Update {u.VersionText} da", $" · update {u.VersionText} available") : "");
        _icon.Text = t.Length > 127 ? t[..127] : t;
    }

    public void Tell(string text) => _icon.ShowBalloonTip(5000, "Gimbo Air", text, Forms.ToolTipIcon.None);

    public static void OpenFolder()
    {
        Directory.CreateDirectory(App.Settings.Folder);
        Process.Start(new ProcessStartInfo(App.Settings.Folder) { UseShellExecute = true });
    }

    public void Dispose()
    {
        _tip.Stop();
        _icon.Visible = false;
        _icon.Dispose();
    }
}
