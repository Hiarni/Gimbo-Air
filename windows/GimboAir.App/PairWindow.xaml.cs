using System.Windows;
using System.Windows.Threading;

namespace GimboAir.App;

/// <summary>„Pixel 8 möchte koppeln“ mit der Zahl zum Vergleichen. Ohne Antwort nach zwei Minuten: abgelehnt.</summary>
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

    public static Task<bool> Ask(string device, string code)
    {
#if DEBUG
        // Für den Test ohne Handy (AirClientTest): Koppeln ohne Rückfrage
        if (Environment.GetEnvironmentVariable("GIMBO_AIR_AUTOPAIR") == "1") return Task.FromResult(true);
#endif
        var w = new PairWindow(device, code);
        w.Show();
        w.Activate();
        return w._result.Task;
    }

    private void OnYes(object sender, RoutedEventArgs e)
    {
        _result.TrySetResult(true);
        Close();
    }

    private void OnNo(object sender, RoutedEventArgs e) => Close();
}
