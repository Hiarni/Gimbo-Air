using Microsoft.Win32;

namespace GimboAir.App.Services;

/// <summary>Mit Windows starten: Eintrag unter HKCU\…\Run (keine Administratorrechte nötig).</summary>
public static class Autostart
{
    private const string Key = @"Software\Microsoft\Windows\CurrentVersion\Run";
    private const string Name = "Gimbo Air";

    public static bool IsOn
    {
        get
        {
            try
            {
                using var k = Registry.CurrentUser.OpenSubKey(Key);
                return k?.GetValue(Name) is string s && s.Contains(Exe, StringComparison.OrdinalIgnoreCase);
            }
            catch
            {
                return false;
            }
        }
    }

    private static string Exe => Environment.ProcessPath ?? "";

    /// <summary>Eintrag setzen oder entfernen; <paramref name="minimized"/> startet nur im Infobereich.</summary>
    public static void Set(bool on, bool minimized)
    {
        try
        {
            using var k = Registry.CurrentUser.CreateSubKey(Key);
            if (on && Exe.Length > 0) k.SetValue(Name, $"\"{Exe}\"" + (minimized ? " --tray" : ""));
            else k.DeleteValue(Name, false);
        }
        catch
        {
            // ohne Autostart weiter
        }
    }
}
