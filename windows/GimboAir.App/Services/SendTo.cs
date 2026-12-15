namespace GimboAir.App.Services;

/// <summary>Verknüpfung „Gimbo Air“ im Senden-an-Menü des Explorers (startet <c>GimboAir.exe --send …</c>).</summary>
public static class SendTo
{
    private static string Link => Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.SendTo), "Gimbo Air.lnk");

    public static void Apply(bool on)
    {
        try
        {
            if (!on)
            {
                File.Delete(Link);
                return;
            }
            if (Environment.ProcessPath is not { } exe) return;
            dynamic shell = Activator.CreateInstance(Type.GetTypeFromProgID("WScript.Shell")!)!;
            var lnk = shell.CreateShortcut(Link);
            lnk.TargetPath = exe;
            lnk.Arguments = "--send";
            lnk.IconLocation = exe + ",0";
            lnk.Description = L.T("In den Air-Ordner kopieren", "Copy into the Air folder");
            lnk.Save();
        }
        catch
        {
            // Senden-an-Ordner gesperrt oder umgeleitet: das Programm läuft trotzdem
        }
    }
}
