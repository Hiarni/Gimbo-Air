using System.Runtime.InteropServices;
using System.Text;
using Microsoft.Win32;

namespace GimboAir.App.Services;

/// <summary>In den Windows-Papierkorb statt endgültig löschen; USB-Sticks und Netzlaufwerke haben keinen: dort wie am Handy in .gimbo-papierkorb für <see cref="Days"/> Tage.</summary>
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
        if (path.Length >= 260 || !HasRecycleBin(path) || !Fits(path)) return ToOwnBin(root, path); // so lange Pfade kann der Windows-Papierkorb nicht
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

    /// <summary>Abgeschaltet oder zu klein löscht der Windows-Papierkorb still endgültig; Grenzen je Laufwerk in der Registry, sonst 5 % des Laufwerks.</summary>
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

    /// <summary>Wie lange der eigene Papierkorb aufbewahrt (Einstellungen); 0 = sofort endgültig weg. Den Windows-Papierkorb leert Windows selbst.</summary>
    public static volatile int Days = 30;

    /// <summary>Stufen wie am Handy: sofort, 1 Tag … 1 Jahr.</summary>
    public static readonly int[] Steps = [0, 1, 3, 7, 14, 30, 60, 90, 180, 365];

    private static long _purged;

    private static bool ToOwnBin(string root, string path)
    {
        try
        {
            var bin = Path.Combine(root, OwnBin);
            // Alte höchstens einmal je Stunde wegräumen: bei tausenden Löschungen sonst jedes Mal der ganze Papierkorb (übers Netz zäh)
            if (DateTime.UtcNow.Ticks - Interlocked.Read(ref _purged) > TimeSpan.TicksPerHour)
            {
                Interlocked.Exchange(ref _purged, DateTime.UtcNow.Ticks);
                Purge(root);
            }
            if (Days == 0) // „sofort“: gar nicht erst aufbewahren
            {
                Wipe(path);
                return !System.IO.File.Exists(path);
            }
            Directory.CreateDirectory(bin);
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

    /// <summary>Endgültig löschen, auch schreibgeschützte Dateien (Windows weigert sich sonst, sie blieben für immer im Papierkorb).</summary>
    private static void Wipe(string path)
    {
        var a = System.IO.File.GetAttributes(path);
        if (a.HasFlag(FileAttributes.ReadOnly)) System.IO.File.SetAttributes(path, a & ~FileAttributes.ReadOnly);
        System.IO.File.Delete(path);
    }

    private static IEnumerable<FileInfo> BinFiles(string root)
    {
        var bin = new DirectoryInfo(Path.Combine(root, OwnBin));
        try { return bin.Exists ? bin.GetFiles() : []; }
        catch (Exception e) when (e is IOException or UnauthorizedAccessException) { return []; }
    }

    /// <summary>Was länger als <see cref="Days"/> im eigenen Papierkorb liegt, endgültig löschen (beim Start, stündlich und beim Löschen).</summary>
    public static void Purge(params string[] roots)
    {
        var old = DateTime.UtcNow.AddDays(-Days).Ticks;
        foreach (var root in roots)
            foreach (var f in BinFiles(root)) // Name beginnt mit dem Zeitpunkt
                if (long.TryParse(f.Name.Split('-')[0], out var t) && t <= old)
                    try { Wipe(f.FullName); } catch (Exception e) when (e is IOException or UnauthorizedAccessException) { }
    }

    /// <summary>Anzahl und Größe im eigenen Papierkorb (Air- und Kamera-Ordner).</summary>
    public static (int Count, long Bytes) Stats(params string[] roots)
    {
        var files = roots.Distinct(StringComparer.OrdinalIgnoreCase).SelectMany(BinFiles).ToList();
        return (files.Count, files.Sum(f => f.Length));
    }

    public static void Empty(params string[] roots)
    {
        foreach (var root in roots)
            foreach (var f in BinFiles(root))
                try { Wipe(f.FullName); } catch (Exception e) when (e is IOException or UnauthorizedAccessException) { }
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

            // Ab 260 Zeichen kann der Windows-Papierkorb nicht mehr: auch auf festen Laufwerken der eigene
            Directory.CreateDirectory(Path.GetDirectoryName(deep)!);
            System.IO.File.WriteAllText(deep, "x");
            if (deep.Length < 260 || !File(root, deep) || System.IO.File.Exists(deep) || Directory.GetFiles(Path.Combine(root, OwnBin)).Length != 2)
                throw new InvalidOperationException("Recycle: Pfad ab 260 Zeichen");

            // Aufbewahren: 8 Tage alt geht bei 7 Tagen weg, 6 Tage alt bleibt; Leeren räumt den Rest; „sofort“ bewahrt nichts auf
            var bin = Path.Combine(root, OwnBin);
            foreach (var f in Directory.GetFiles(bin)) System.IO.File.Delete(f);
            System.IO.File.WriteAllText(Path.Combine(bin, $"{DateTime.UtcNow.AddDays(-8).Ticks}-alt.txt"), "xx");
            System.IO.File.WriteAllText(Path.Combine(bin, $"{DateTime.UtcNow.AddDays(-6).Ticks}-neu.txt"), "xxx");
            Days = 7;
            Purge(root);
            if (Stats(root, root) != (1, 3)) throw new InvalidOperationException("Recycle: Aufbewahren löscht das Falsche");
            Empty(root);
            if (Stats(root).Count != 0) throw new InvalidOperationException("Recycle: Leeren");
            Days = 0;
            var now = Path.Combine(root, "weg.txt");
            System.IO.File.WriteAllText(now, "x");
            System.IO.File.SetAttributes(now, FileAttributes.ReadOnly);
            if (!ToOwnBin(root, now) || System.IO.File.Exists(now) || Stats(root).Count != 0) throw new InvalidOperationException("Recycle: sofort löschen");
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
