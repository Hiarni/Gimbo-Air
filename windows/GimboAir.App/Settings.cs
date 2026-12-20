using System.Security.Cryptography;
using System.Text;
using System.Text.Json;

namespace GimboAir.App;

/// <summary>Ein gekoppeltes Handy. Gespeichert wird nur der Hash seines Schlüssels.</summary>
public sealed class Device
{
    public string Name { get; set; } = "";
    public string TokenHash { get; set; } = "";
    public DateTime Paired { get; set; }
    public DateTime? LastSeen { get; set; }
}

/// <summary>Einstellungen als JSON unter %APPDATA%\Gimbo Air. Zugriff aus dem Server-Thread, daher alles unter <see cref="Lock"/>.</summary>
public sealed class Settings
{
    /// <summary>GIMBO_AIR_HOME setzt einen eigenen Ordner für Einstellungen (Ende-zu-Ende-Test, siehe android LiveTest).</summary>
    public static readonly string Dir = Environment.GetEnvironmentVariable("GIMBO_AIR_HOME") is { Length: > 0 } home
        ? home
        : Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.ApplicationData), "Gimbo Air");
    private static readonly string File = Path.Combine(Dir, "settings.json");
    public static readonly object Lock = new();

    /// <summary>Der Air-Ordner: was hier liegt, landet am Handy und umgekehrt.</summary>
    public string Folder { get; set; } = Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.UserProfile), "Gimbo Air");

    /// <summary>Kamera-Upload vom Handy (nur in diese Richtung): liegt außerhalb des Air-Ordners, damit nichts zurück aufs Handy kommt.</summary>
    public string CameraFolder { get; set; } = Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.MyPictures), "Gimbo Air Kamera");

    /// <summary>Wechselt mit dem Ordner. Das Handy fängt dann neu an (zusammenführen statt löschen).</summary>
    public string FolderId { get; set; } = Guid.NewGuid().ToString("N");

    public bool Paused { get; set; }

    /// <summary>Kleines Fenster mit dem Fortschritt beim Übertragen.</summary>
    public bool ShowProgress { get; set; } = true;

    /// <summary>Kurze Windows-Meldung, wenn Dateien vom Handy angekommen sind (Klick zeigt sie im Explorer).</summary>
    public bool NotifyArrival { get; set; } = true;

    /// <summary>Liste der letzten Übertragungen im Fenster am Symbol.</summary>
    public bool KeepHistory { get; set; } = true;

    /// <summary>Neue Versionen von GitHub selbst einspielen (nur wenn gerade nichts übertragen wird).</summary>
    public bool AutoUpdate { get; set; } = true;

    /// <summary>Rechtsklick › Senden an › Gimbo Air im Explorer.</summary>
    public bool SendTo { get; set; } = true;

    /// <summary>Tage im eigenen Papierkorb (USB-Sticks, Netzlaufwerke, sehr große Dateien); 0 = sofort endgültig.</summary>
    public int BinDays { get; set; } = 30;
    public List<Device> Devices { get; set; } = [];

    public static Settings Load()
    {
        try
        {
            return JsonSerializer.Deserialize<Settings>(System.IO.File.ReadAllText(File)) ?? new();
        }
        catch
        {
            return new(); // keine oder kaputte Datei: Standardwerte
        }
    }

    public void Save()
    {
        lock (Lock)
        {
            Directory.CreateDirectory(Dir);
            var tmp = File + ".tmp"; // erst komplett schreiben, dann tauschen: ein Absturz hinterlässt nie eine halbe Datei
            System.IO.File.WriteAllText(tmp, JsonSerializer.Serialize(this, new JsonSerializerOptions { WriteIndented = true }));
            System.IO.File.Move(tmp, File, true);
        }
    }

    public static string Hash(string token) => Convert.ToHexStringLower(SHA256.HashData(Encoding.UTF8.GetBytes(token)));

    public Device? FindDevice(string? token)
    {
        if (string.IsNullOrEmpty(token)) return null;
        var h = Hash(token);
        lock (Lock) return Devices.FirstOrDefault(d => CryptographicOperations.FixedTimeEquals(Encoding.ASCII.GetBytes(d.TokenHash), Encoding.ASCII.GetBytes(h)));
    }
}
