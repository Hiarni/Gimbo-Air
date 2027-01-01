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

    /// <summary>Kennung, die im Air-Ordner selbst liegt (<see cref="SameFolder"/>); leer = noch keine.</summary>
    public string FolderMark { get; set; } = "";

    public bool Paused { get; set; }

    public bool ShowProgress { get; set; } = true;

    public bool NotifyArrival { get; set; } = true;

    public bool KeepHistory { get; set; } = true;

    public bool AutoUpdate { get; set; } = true;

    public bool SendTo { get; set; } = true;

    /// <summary>Tage im eigenen Papierkorb (USB-Sticks, Netzlaufwerke, sehr große Dateien); 0 = sofort endgültig.</summary>
    public int BinDays { get; set; } = 30;
    public List<Device> Devices { get; set; } = [];

    /// <summary>Noch nie gestartet (oder zurückgesetzt).</summary>
    public static bool FirstStart => !System.IO.File.Exists(File);

    public static Settings Load() => Load(File);

    internal static Settings Load(string file)
    {
        for (var i = 0; ; i++)
            try
            {
                return JsonSerializer.Deserialize<Settings>(System.IO.File.ReadAllText(file)) ?? new();
            }
            catch (Exception e) when (e is FileNotFoundException or DirectoryNotFoundException)
            {
                return new(); // erster Start: Standardwerte
            }
            catch (Exception e) when (i < 20 && e is (IOException or UnauthorizedAccessException))
            {
                Thread.Sleep(100); // gerade gesperrt (Sicherung, Virenscanner): sonst wären beim nächsten Speichern alle Kopplungen weg
            }
            catch
            {
                // Kaputte Datei: Standardwerte, die alte zum Nachsehen aufheben
                try { System.IO.File.Copy(file, file + ".kaputt", true); }
                catch (Exception e) when (e is IOException or UnauthorizedAccessException) { }
                return new();
            }
    }

    public void Save() => Save(File);

    internal void Save(string file)
    {
        lock (Lock)
        {
            Directory.CreateDirectory(Path.GetDirectoryName(file)!);
            var tmp = file + ".tmp"; // erst komplett schreiben, dann tauschen: ein Absturz hinterlässt nie eine halbe Datei
            for (var i = 0; ; i++)
                try
                {
                    System.IO.File.WriteAllText(tmp, JsonSerializer.Serialize(this, new JsonSerializerOptions { WriteIndented = true }));
                    System.IO.File.Move(tmp, file, true);
                    return;
                }
                catch (Exception e) when (i < 20 && e is (IOException or UnauthorizedAccessException))
                {
                    Thread.Sleep(100); // gerade gesperrt (Sicherung, Virenscanner), wie beim Laden
                }
        }
    }

    /// <summary>Anderen Air-Ordner wählen: neue Kennung, das Handy führt dann zusammen statt zu löschen. Derselbe noch einmal (z. B. Stick wieder da): der gemeinsame Stand gilt weiter.</summary>
    internal void Choose(string folder)
    {
        static string Norm(string p) => Path.TrimEndingDirectorySeparator(Path.GetFullPath(p));
        lock (Lock)
        {
            if (!Norm(folder).Equals(Norm(Folder), StringComparison.OrdinalIgnoreCase)) (FolderId, FolderMark) = (Guid.NewGuid().ToString("N"), "");
            Folder = folder;
        }
    }

    private static readonly Lock Marking = new();

    private const string Unmarked = "-";

    /// <summary>
    /// Liegt am Pfad noch derselbe Ordner? Ein anderer Stick unter demselben Buchstaben oder ein neu angelegter Ordner sähe für das Handy sonst aus wie „alles gelöscht“.
    /// Erkannt wird er an einer versteckten Datei darin, wie am Handy.
    /// </summary>
    /// <returns>false = ein anderer: er hat jetzt eine neue <see cref="FolderId"/>, das Handy führt neu zusammen.</returns>
    internal bool SameFolder(Action save)
    {
        lock (Marking)
        {
            string root, known;
            lock (Lock) (root, known) = (Folder, FolderMark);
            if (!Directory.Exists(root)) return true; // weg ist nicht ausgetauscht, das meldet die Liste
            var file = Path.Combine(root, Services.SafePath.Own + "-ordner");
            var mark = "";
            try
            {
                mark = System.IO.File.ReadAllText(file).Trim();
            }
            catch (FileNotFoundException) { }
            catch (Exception e) when (e is IOException or UnauthorizedAccessException)
            {
                return true; // gerade gesperrt: beim nächsten Mal
            }
            if (mark.Length > 0 && mark == known) return true;
            if (mark.Length == 0)
                try
                {
                    System.IO.File.Delete(file); // leer: eine versteckte ließe sich nicht überschreiben
                    mark = Guid.NewGuid().ToString("N");
                    System.IO.File.WriteAllText(file, mark);
                    System.IO.File.SetAttributes(file, FileAttributes.Hidden);
                }
                catch (Exception e) when (e is IOException or UnauthorizedAccessException)
                {
                    if (known == Unmarked) return true;
                    mark = Unmarked; // nicht beschreibbar; kommt danach einer mit Kennung, ist es ein anderer
                }
            lock (Lock)
            {
                if (Folder != root) return true;
                FolderMark = mark;
                if (known.Length > 0) FolderId = Guid.NewGuid().ToString("N");
            }
            save();
            return known.Length == 0;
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
