using System.Runtime.InteropServices;
using System.Text;
using Microsoft.Win32;

namespace GimboAir.App.Services;

/// <summary>
/// In den Windows-Papierkorb statt endgültig löschen (still, ohne Rückfrage und ohne Fehlerfenster). USB-Sticks und Netzlaufwerke
/// haben keinen: dort wie am Handy in .gimbo-papierkorb im Air-Ordner, 30 Tage lang.
/// </summary>
public static class Recycle
{
    [StructLayout(LayoutKind.Sequential, CharSet = CharSet.Unicode)]
    private struct SHFILEOPSTRUCT
    {
        public IntPtr hwnd;
        public uint wFunc;
        public string pFrom;
        public string? pTo;
        public ushort fFlags;
        public int fAnyOperationsAborted;
        public IntPtr hNameMappings;
        public string? lpszProgressTitle;
    }

    [DllImport("shell32.dll", CharSet = CharSet.Unicode)]
    private static extern int SHFileOperation(ref SHFILEOPSTRUCT op);

    private const uint FO_DELETE = 3;
    private const ushort FOF_SILENT = 0x4, FOF_NOCONFIRMATION = 0x10, FOF_ALLOWUNDO = 0x40, FOF_NOERRORUI = 0x400;

    private const uint FO_COPY = 2;
    private const ushort FOF_RENAMEONCOLLISION = 0x8, FOF_NOCONFIRMMKDIR = 0x200;

    /// <summary>„Senden an“: Dateien und ganze Ordner hineinkopieren, mit dem Fortschritt von Windows; Gleichnamiges bekommt „(2)“.</summary>
    public static void CopyInto(IEnumerable<string> paths, string dir)
    {
        var op = new SHFILEOPSTRUCT
        {
            wFunc = FO_COPY,
            pFrom = string.Join("\0", paths) + "\0\0",
            pTo = dir + "\0\0",
            fFlags = FOF_RENAMEONCOLLISION | FOF_NOCONFIRMMKDIR | FOF_ALLOWUNDO,
        };
        SHFileOperation(ref op);
    }

    public const string OwnBin = ".gimbo-papierkorb";

    public static bool File(string root, string path)
    {
        if (!HasRecycleBin(path) || !Fits(path)) return ToOwnBin(root, path);
        var op = new SHFILEOPSTRUCT
        {
            wFunc = FO_DELETE,
            pFrom = path + "\0\0",
            fFlags = FOF_ALLOWUNDO | FOF_NOCONFIRMATION | FOF_SILENT | FOF_NOERRORUI,
        };
        return SHFileOperation(ref op) == 0 && !System.IO.File.Exists(path);
    }

    /// <summary>Windows löscht ohne Papierkorb sonst still endgültig (Rückfrage ist abgeschaltet).</summary>
    private static bool HasRecycleBin(string path)
    {
        try
        {
            var drive = Path.GetPathRoot(Path.GetFullPath(path));
            return drive is { Length: > 0 } && !drive.StartsWith(@"\\") && new DriveInfo(drive).DriveType == DriveType.Fixed;
        }
        catch (Exception e) when (e is ArgumentException or IOException)
        {
            return false;
        }
    }

    [DllImport("kernel32.dll", CharSet = CharSet.Unicode)]
    private static extern bool GetVolumeNameForVolumeMountPoint(string mountPoint, StringBuilder name, int size);

    /// <summary>
    /// Nimmt der Windows-Papierkorb die Datei wirklich? Ist er abgeschaltet oder die Datei größer als er fassen darf, löscht Windows
    /// still endgültig. Die Grenzen stehen je Laufwerk in der Registry; fehlen sie, gilt der Standard (5 % des Laufwerks).
    /// </summary>
    private static bool Fits(string path)
    {
        try
        {
            var drive = Path.GetPathRoot(Path.GetFullPath(path))!;
            var size = new FileInfo(path).Length;
            var name = new StringBuilder(64);
            if (GetVolumeNameForVolumeMountPoint(drive, name, name.Capacity))
            {
                var guid = name.ToString()[(name.ToString().IndexOf('{'))..].TrimEnd('\\');
                using var key = Registry.CurrentUser.OpenSubKey($@"Software\Microsoft\Windows\CurrentVersion\Explorer\BitBucket\Volume\{guid}");
                if (key?.GetValue("NukeOnDelete") is int nuke && nuke != 0) return false;
                if (key?.GetValue("MaxCapacity") is int mb) return size < (long)mb << 20;
            }
            return size < new DriveInfo(drive).TotalSize / 20;
        }
        catch (Exception e) when (e is ArgumentException or IOException or UnauthorizedAccessException or System.Security.SecurityException)
        {
            return false; // im Zweifel der eigene Papierkorb: der löscht sicher nichts endgültig
        }
    }

    private static long _purged;

    private static bool ToOwnBin(string root, string path)
    {
        try
        {
            var bin = Path.Combine(root, OwnBin);
            Directory.CreateDirectory(bin);
            var old = DateTime.UtcNow.AddDays(-30).Ticks;
            // Alte höchstens einmal je Stunde wegräumen: bei tausenden Löschungen sonst jedes Mal der ganze Papierkorb (übers Netz zäh)
            if (DateTime.UtcNow.Ticks - Interlocked.Read(ref _purged) > TimeSpan.TicksPerHour)
            {
                Interlocked.Exchange(ref _purged, DateTime.UtcNow.Ticks);
                foreach (var f in Directory.EnumerateFiles(bin)) // Name beginnt mit dem Zeitpunkt
                    if (long.TryParse(Path.GetFileName(f).Split('-')[0], out var t) && t < old) System.IO.File.Delete(f);
            }
            var rel = Path.GetRelativePath(root, path).Replace(Path.DirectorySeparatorChar, '_');
            if (rel.Length > 200) rel = rel[^200..]; // ein Name darf höchstens 255 Zeichen haben, tiefe Pfade wären sonst zu lang
            System.IO.File.Move(path, Path.Combine(bin, $"{DateTime.UtcNow.Ticks}-{rel}"));
            return true;
        }
        catch (Exception e) when (e is IOException or UnauthorizedAccessException)
        {
            return false;
        }
    }

    /// <summary>Wirft, wenn der eigene Papierkorb eine Datei aus einem tiefen Pfad nicht aufnimmt (läuft mit --selfcheck).</summary>
    public static void SelfCheck()
    {
        var root = Path.Combine(Path.GetTempPath(), "gimbo-selfcheck-" + Guid.NewGuid().ToString("N"));
        try
        {
            var deep = Path.Combine(root, new string('a', 120), new string('b', 120) + ".txt");
            Directory.CreateDirectory(Path.GetDirectoryName(deep)!);
            System.IO.File.WriteAllText(deep, "x");
            if (!ToOwnBin(root, deep) || System.IO.File.Exists(deep) || Directory.GetFiles(Path.Combine(root, OwnBin)).Length != 1)
                throw new InvalidOperationException("Recycle: eigener Papierkorb nimmt eine Datei aus einem tiefen Pfad nicht auf");
        }
        finally
        {
            Directory.Delete(root, true);
        }
    }

    /// <summary>Leere Ordner über einer gelöschten Datei bis zum Air-Ordner entfernen.</summary>
    public static void EmptyParents(string root, string file)
    {
        var dir = Path.GetDirectoryName(file);
        var top = Path.GetFullPath(root).TrimEnd(Path.DirectorySeparatorChar);
        while (dir != null && dir.Length > top.Length && dir.StartsWith(top, StringComparison.OrdinalIgnoreCase))
        {
            try
            {
                if (Directory.EnumerateFileSystemEntries(dir).Any()) return;
                Directory.Delete(dir);
            }
            catch
            {
                return;
            }
            dir = Path.GetDirectoryName(dir);
        }
    }
}
