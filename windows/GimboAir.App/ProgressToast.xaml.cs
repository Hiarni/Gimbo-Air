using System.Runtime.InteropServices;
using System.Windows;
using System.Windows.Interop;
using GimboAir.App.Services;

namespace GimboAir.App;

/// <summary>Fortschritt über dem Infobereich, solange übertragen wird; nimmt nie den Fokus.</summary>
public partial class ProgressToast : TrayPane
{
    private static ProgressToast? _win;
    private static Transfer? _last;
    private static DateTime? _busySince;
    private static DateTime _idleSince = DateTime.MinValue;
    private static int _batchStart;
    private static bool _dismissed;

    public ProgressToast()
    {
        CloseOnDeactivate = false;
        InitializeComponent();
        CloseButton.Content = Glyph("", 11, CloseButton.Foreground);
        SourceInitialized += (_, _) =>
        {
            var h = new WindowInteropHelper(this).Handle; // WS_EX_NOACTIVATE | WS_EX_TOOLWINDOW: nie in den Vordergrund, nicht in Alt+Tab
            SetWindowLong(h, -20, GetWindowLong(h, -20) | 0x08000000 | 0x80);
        };
        Loaded += (_, _) => PlaceBottomRight();
    }

    /// <summary>Alle 300 ms aus der App: erst ab 1 s Übertragung zeigen (kurze Dateien flackern nicht), 2 s nach dem Ende ausblenden.</summary>
    public static void Tick()
    {
        var now = DateTime.UtcNow;
        var run = Activity.Current();
        if (run != null)
        {
            if (now - _idleSince > TimeSpan.FromSeconds(2)) // neuer Schwung; Lücken zwischen kleinen Dateien zählen nicht als Ende
            {
                _batchStart = Volatile.Read(ref Activity.Finished);
                _busySince = now;
            }
            _idleSince = now;
            _last = run;
        }
        var idle = now - _idleSince;
        if (idle > TimeSpan.FromSeconds(2)) _dismissed = false; // nächster Schwung zeigt sich wieder
        var show = App.Settings.ShowProgress && !_dismissed && !IsOpen<Flyout>() && _last != null && idle < TimeSpan.FromSeconds(2)
            && (_win != null || _busySince is { } b && now - b > TimeSpan.FromSeconds(1));
        if (!show)
        {
            _win?.CloseOnce();
            _win = null;
            return;
        }
        if (_win == null)
        {
            _win = new ProgressToast();
            _win.Show();
        }
        _win.Fill(run ?? _last!, run == null && idle > TimeSpan.FromMilliseconds(700)); // kurze Lücke zwischen Dateien ist noch nicht „fertig“
    }

    private void Fill(Transfer t, bool finished)
    {
        var (glyph, color, what) = Look(t.Dir);
        var stopped = finished && t.Done < t.Total; // WLAN weg mitten in der Datei
        finished &= !stopped;
        SetBubble(KindIcon, finished ? "" : glyph, finished ? Mint : color);
        var n = Volatile.Read(ref Activity.Finished) - _batchStart;
        Head.Text = finished ? L.T("Gimbo Air · fertig", "Gimbo Air · done") : stopped ? L.T("Gimbo Air · unterbrochen", "Gimbo Air · interrupted") : $"Gimbo Air · {what}";
        Info.Text = finished
            ? L.T($"{n} {(n == 1 ? "Datei" : "Dateien")} übertragen", $"{n} {(n == 1 ? "file" : "files")} transferred")
            : $"{t.Name} · {t.Percent:0} %" + (!stopped && t.BytesPerSecond > 0 ? $" · {Activity.Size(t.BytesPerSecond)}/s" : "") + (n > 0 ? L.T($" · {n} fertig", $" · {n} done") : "");
        SetBar(Bar, finished ? 100 : t.Percent);
    }

    private void OnClose(object sender, RoutedEventArgs e)
    {
        _dismissed = true;
        CloseOnce();
        _win = null;
    }

    [DllImport("user32.dll", EntryPoint = "GetWindowLongPtrW")]
    private static extern nint GetWindowLong(nint hwnd, int index);

    [DllImport("user32.dll", EntryPoint = "SetWindowLongPtrW")]
    private static extern nint SetWindowLong(nint hwnd, int index, nint value);
}
