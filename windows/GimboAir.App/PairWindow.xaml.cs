using System.Windows;
using System.Windows.Threading;

namespace GimboAir.App;

/// <summary>Koppeln mit Zahl zum Vergleichen; ohne Antwort nach zwei Minuten abgelehnt.</summary>
public partial class PairWindow : Window
{
    private readonly TaskCompletionSource<bool> _result = new();

    private PairWindow(string device, string code)
    {
        InitializeComponent();
        Heading.Text = L.T($"{device} möchte koppeln", $"{device} wants to pair");
        Hint.Text = L.T("Zulassen, wenn am Handy dieselbe Zahl steht.", "Allow if the phone shows the same number.");
        Code.Text = code;
        No.Content = L.T("Ablehnen", "Decline");
        Yes.Content = L.T("Zulassen", "Allow");
        Closed += (_, _) => _result.TrySetResult(false);
        var timer = new DispatcherTimer { Interval = TimeSpan.FromMinutes(2) };
        timer.Tick += (_, _) => Close();
        timer.Start();
    }

    /// <param name="gone">Handy hat abgebrochen oder ist weg: Fenster schließen.</param>
    public static Task<bool> Ask(string device, string code, CancellationToken gone)
    {
#if DEBUG
        // Für den Test ohne Handy (AirClientTest): Koppeln ohne Rückfrage
        if (Environment.GetEnvironmentVariable("GIMBO_AIR_AUTOPAIR") == "1") return Task.FromResult(true);
#endif
        var w = new PairWindow(device, code);
        // Kein Knopf reagiert auf die Eingabetaste: wer gerade tippt, wenn das Fenster kommt, soll nicht aus Versehen zulassen
        w.Show();
        w.Activate();
        gone.Register(() => w.Dispatcher.BeginInvoke(w.Close));
        return w._result.Task;
    }

    private void OnYes(object sender, RoutedEventArgs e)
    {
        _result.TrySetResult(true);
        Close();
    }

    private void OnNo(object sender, RoutedEventArgs e) => Close();
}
