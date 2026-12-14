using System.Runtime.InteropServices;
using System.Windows;
using System.Windows.Controls;
using System.Windows.Input;
using System.Windows.Interop;
using System.Windows.Media;
using GimboAir.App.Services;

namespace GimboAir.App;

/// <summary>Rahmenloses Fenster am Infobereich (Flyout, Menü, Fortschritt): runde Ecken wie Windows 11, schließt beim Fokusverlust genau einmal.</summary>
public class TrayPane : Window
{
    internal static bool Pinned { get; set; } // nur beim Entwickeln (--flyout): offen lassen, damit man es ansehen kann
    private static readonly Dictionary<Type, TrayPane> Open = [];
    private static readonly Dictionary<Type, DateTime> ClosedAt = [];

    public bool IsClosing { get; private set; }
    protected bool CloseOnDeactivate { get; init; } = true;

    public TrayPane()
    {
        WindowStyle = WindowStyle.None;
        ResizeMode = ResizeMode.NoResize;
        ShowInTaskbar = false;
        Topmost = true;
        SizeToContent = SizeToContent.Height;
        SourceInitialized += (_, _) =>
        {
            var round = 2; // DWMWA_WINDOW_CORNER_PREFERENCE = DWMWCP_ROUND (Windows 11, älteres Windows ignoriert es)
            DwmSetWindowAttribute(new WindowInteropHelper(this).Handle, 33, ref round, sizeof(int));
        };
        Deactivated += (_, _) =>
        {
            if (CloseOnDeactivate && !Pinned) CloseOnce();
        };
        Closing += (_, _) => IsClosing = true;
        Closed += (_, _) =>
        {
            if (Open.TryGetValue(GetType(), out var w) && w == this)
            {
                Open.Remove(GetType());
                ClosedAt[GetType()] = DateTime.UtcNow;
            }
        };
        KeyDown += (_, e) =>
        {
            if (e.Key == Key.Escape) CloseOnce();
        };
    }

    /// <summary>Close() während des Schließens ließ das Programm abstürzen (z. B. „Einstellungen“ holt ein anderes Fenster nach vorn).</summary>
    public void CloseOnce()
    {
        if (!IsClosing) Close();
    }

    public static bool IsOpen<T>() where T : TrayPane => Open.ContainsKey(typeof(T));

    /// <summary>Klick aufs Symbol: öffnen oder, wenn offen, schließen.</summary>
    public static void Toggle<T>() where T : TrayPane, new()
    {
        if (Open.TryGetValue(typeof(T), out var open))
        {
            open.CloseOnce();
            return;
        }
        // Der Klick aufs Symbol hat es eben schon durch Fokusverlust geschlossen: nicht gleich wieder öffnen
        if (ClosedAt.TryGetValue(typeof(T), out var t) && DateTime.UtcNow - t < TimeSpan.FromMilliseconds(400)) return;
        var w = new T();
        Open[typeof(T)] = w;
        w.Show();
        w.Activate();
    }

    protected void PlaceBottomRight()
    {
        var area = SystemParameters.WorkArea; // über der Taskleiste, rechts unten wie die Windows-Flyouts
        Left = area.Right - ActualWidth - 12;
        Top = area.Bottom - ActualHeight - 12;
    }

    /// <summary>Links oberhalb des Mauszeigers (Bildschirmpixel), im Arbeitsbereich.</summary>
    protected void PlaceAtCursor()
    {
        var p = System.Windows.Forms.Cursor.Position;
        var dpi = VisualTreeHelper.GetDpi(this); // shortcut: DPI des Fensters, bei Bildschirmen mit verschiedener Skalierung ungenau
        var area = SystemParameters.WorkArea;
        Left = Math.Max(area.Left + 8, Math.Min(p.X / dpi.DpiScaleX - ActualWidth, area.Right - ActualWidth - 8));
        Top = Math.Max(area.Top + 8, Math.Min(p.Y / dpi.DpiScaleY - ActualHeight, area.Bottom - ActualHeight - 8));
    }

    // ---------------------------------------------------------------- gemeinsame Bausteine

    public static readonly Color Sky = Color.FromRgb(0x4F, 0x8C, 0xFF), Mint = Color.FromRgb(0x2F, 0xC9, 0xA0), Red = Color.FromRgb(0xE8, 0x6B, 0x6B);

    /// <summary>Zustand für den Kopf von Menü und Flyout.</summary>
    public static (string Text, Color Dot) State()
    {
        var s = App.Settings;
        var recent = Activity.LastSeen is { } t && DateTime.Now - t < TimeSpan.FromMinutes(1);
        var text = s.Paused ? L.T("angehalten", "paused")
            : Activity.Current() != null ? L.T("überträgt", "transferring")
            : recent ? L.T("verbunden", "connected")
            : Activity.LastSeen is { } seen ? L.T($"zuletzt {seen:t}", $"last seen {seen:t}")
            : s.Devices.Count > 0 ? L.T("wartet auf das Handy", "waiting for the phone")
            : L.T("am Handy „PC suchen“ tippen", "tap “Find PC” on the phone");
        return (text, s.Paused ? Color.FromRgb(0xE0, 0xA0, 0x30) : recent ? Color.FromRgb(0x3D, 0xDC, 0xB4) : Colors.Gray);
    }

    public static string PhoneName()
    {
        var s = App.Settings;
        lock (Settings.Lock) return Activity.LastDevice ?? (s.Devices.Count > 0 ? s.Devices[0].Name : L.T("Kein Handy gekoppelt", "No phone paired"));
    }

    /// <summary>Symbol, Farbe und Text je Richtung (am PC: vom Handy = herein).</summary>
    public static (string Glyph, Color Color, string What) Look(Direction d) => d switch
    {
        Direction.FromPhone => ("", Mint, L.T("vom Handy", "from phone")),
        Direction.ToPhone => ("", Sky, L.T("zum Handy", "to phone")),
        _ => ("", Red, L.T("gelöscht · im Papierkorb", "deleted · in recycle bin")),
    };

    public static TextBlock Glyph(string g, double size, Brush brush) => new()
    {
        Text = g,
        FontFamily = new FontFamily("Segoe Fluent Icons, Segoe MDL2 Assets"),
        FontSize = size,
        Foreground = brush,
        HorizontalAlignment = HorizontalAlignment.Center,
        VerticalAlignment = VerticalAlignment.Center,
    };

    /// <summary>Runder getönter Hintergrund mit Symbol.</summary>
    public static void SetBubble(Border b, string glyph, Color c)
    {
        b.Background = new SolidColorBrush(Color.FromArgb(0x30, c.R, c.G, c.B));
        b.Child = Glyph(glyph, 14, new SolidColorBrush(c));
    }

    /// <summary>Knopf-Inhalt mit Symbol davor.</summary>
    public static StackPanel IconText(string glyph, string text)
    {
        var p = new StackPanel { Orientation = Orientation.Horizontal };
        var g = Glyph(glyph, 14, SystemColors.ControlTextBrush);
        g.SetResourceReference(TextBlock.ForegroundProperty, "TextFillColorPrimaryBrush");
        g.Margin = new Thickness(0, 0, 8, 0);
        p.Children.Add(g);
        p.Children.Add(new TextBlock { Text = text, VerticalAlignment = VerticalAlignment.Center });
        return p;
    }

    /// <summary>Fortschrittsbalken im Air-Verlauf: zwei Spalten im Verhältnis der Prozente.</summary>
    public static void SetBar(Grid bar, double percent)
    {
        if (bar.Children.Count == 0)
        {
            bar.Height = 5;
            bar.Margin = new Thickness(0, 7, 0, 0);
            bar.ColumnDefinitions.Add(new ColumnDefinition());
            bar.ColumnDefinitions.Add(new ColumnDefinition());
            var track = new Border { CornerRadius = new CornerRadius(3) };
            track.SetResourceReference(Border.BackgroundProperty, "ControlStrongFillColorDisabledBrush");
            Grid.SetColumnSpan(track, 2);
            bar.Children.Add(track);
            bar.Children.Add(new Border { CornerRadius = new CornerRadius(3), Background = (Brush)Application.Current.FindResource("AirGradient") });
        }
        var p = Math.Clamp(percent, 0, 100);
        bar.ColumnDefinitions[0].Width = new GridLength(p, GridUnitType.Star);
        bar.ColumnDefinitions[1].Width = new GridLength(100 - p, GridUnitType.Star);
    }

    [DllImport("dwmapi.dll")]
    private static extern int DwmSetWindowAttribute(IntPtr hwnd, int attr, ref int value, int size);
}
