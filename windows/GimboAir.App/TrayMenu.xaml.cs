using System.Windows;
using System.Windows.Controls;
using System.Windows.Media;
using System.Windows.Shapes;
using GimboAir.App.Services;

namespace GimboAir.App;

/// <summary>Rechtsklick aufs Tray-Symbol: eigenes Menü im Air-Stil statt des grauen Windows-Menüs.</summary>
public partial class TrayMenu : TrayPane
{
    public TrayMenu()
    {
        InitializeComponent();
        var (state, dot) = State();
        StateText.Text = Activity.LastDevice is { } d && state == L.T("verbunden", "connected") ? L.T($"verbunden mit {d}", $"connected to {d}") : state;
        Dot.Fill = new SolidColorBrush(dot);
        var paused = App.Settings.Paused;
        Add("", L.T("Ordner öffnen", "Open folder"), Tray.OpenFolder);
        Add(paused ? "" : "", paused ? L.T("Fortsetzen", "Resume") : L.T("Anhalten", "Pause"), () =>
        {
            lock (Settings.Lock) App.Settings.Paused = !paused;
            App.Settings.Save();
        });
        Add("", L.T("Einstellungen", "Settings"), App.Me.ShowSettings);
        if (App.Updating) Add("\uE896", L.T("Update wird installiert …", "Installing update …"), () => { });
        else if (App.Update is { } u) Add("\uE896", L.T($"Update {u.VersionText} installieren", $"Install update {u.VersionText}"), () => _ = App.Me.InstallUpdate(), Mint);
        else Add("\uE72C", L.T("Nach Updates suchen", "Check for updates"), async () =>
        {
            await App.Me.CheckUpdate();
            App.Me.Tell(App.UpdateError ?? (App.Update is { } n
                ? L.T($"Update {n.VersionText} ist da: Rechtsklick › installieren", $"Update {n.VersionText} available: right-click › install")
                : L.T("Gimbo Air ist aktuell", "Gimbo Air is up to date")));
        });
        Separator();
        Add("", L.T("Beenden", "Quit"), App.Me.Quit, Red);
        Loaded += (_, _) =>
        {
            PlaceAtCursor();
            ((Button)Items.Children[0]).Focus(); // Pfeiltasten und Enter gehen sofort
        };
    }

    private void Add(string glyph, string text, Action action, Color? color = null)
    {
        var g = Glyph(glyph, 15, new SolidColorBrush(color ?? Sky));
        g.Width = 18;
        g.Margin = new Thickness(0, 0, 12, 0);
        var row = new StackPanel { Orientation = Orientation.Horizontal };
        row.Children.Add(g);
        row.Children.Add(new TextBlock { Text = text, FontSize = 13, VerticalAlignment = VerticalAlignment.Center });
        var b = new Button { Style = (Style)FindResource("MenuRow"), Content = row };
        b.Click += (_, _) =>
        {
            CloseOnce();
            action();
        };
        Items.Children.Add(b);
    }

    private void Separator()
    {
        var r = new Rectangle { Height = 1, Margin = new Thickness(12, 5, 12, 5) };
        r.SetResourceReference(Shape.FillProperty, "CardStrokeColorDefaultBrush");
        Items.Children.Add(r);
    }
}
