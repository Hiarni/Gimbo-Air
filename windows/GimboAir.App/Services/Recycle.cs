using System.Runtime.InteropServices;

namespace GimboAir.App.Services;

/// <summary>In den Windows-Papierkorb statt endgültig löschen (still, ohne Rückfrage und ohne Fehlerfenster).</summary>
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

    public static bool File(string path)
    {
        var op = new SHFILEOPSTRUCT
        {
            wFunc = FO_DELETE,
            pFrom = path + "\0\0",
            fFlags = FOF_ALLOWUNDO | FOF_NOCONFIRMATION | FOF_SILENT | FOF_NOERRORUI,
        };
        return SHFileOperation(ref op) == 0 && !System.IO.File.Exists(path);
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
