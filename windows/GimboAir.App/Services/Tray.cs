using System.Diagnostics;
using System.Windows;
using Forms = System.Windows.Forms;

namespace GimboAir.App.Services;

/// <summary>Symbol im Infobereich: Klick öffnet das Flyout, Rechtsklick ein kleines Menü, beim Überfahren der Zustand.</summary>
public sealed class Tray : IDisposable
{
    private readonly Forms.NotifyIcon _icon;
    private readonly System.Windows.Threading.DispatcherTimer _tip = new() { Interval = TimeSpan.FromSeconds(5) };

    public Tray(Action open, Action quit)
    {
        var stream = Application.GetResourceStream(new Uri("pack://application:,,,/Assets/GimboAir.ico"))?.Stream;
        var menu = new Forms.ContextMenuStrip();
        menu.Items.Add(L.T("Ordner öffnen", "Open folder"), null, (_, _) => OpenFolder());
        menu.Items.Add(L.T("Einstellungen", "Settings"), null, (_, _) => open());
        menu.Items.Add(new Forms.ToolStripSeparator());
        menu.Items.Add(L.T("Beenden", "Quit"), null, (_, _) => quit());
        _icon = new Forms.NotifyIcon
        {
            Icon = stream != null ? new System.Drawing.Icon(stream, Forms.SystemInformation.SmallIconSize) : System.Drawing.SystemIcons.Application,
            Text = "Gimbo Air",
            ContextMenuStrip = menu,
            Visible = true,
        };
        _icon.MouseClick += (_, e) =>
        {
            if (e.Button == Forms.MouseButtons.Left) Flyout.Toggle();
        };
        _tip.Tick += (_, _) => SetTip();
        _tip.Start();
    }

    private void SetTip()
    {
        var t = "Gimbo Air" + (App.Settings.Paused ? L.T(" · angehalten", " · paused")
            : Activity.LastDevice is { } d && Activity.LastSeen is { } seen ? $" · {d} · {seen:t}" : "");
        _icon.Text = t.Length > 127 ? t[..127] : t;
    }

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
