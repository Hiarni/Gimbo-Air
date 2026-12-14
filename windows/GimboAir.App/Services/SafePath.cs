using System.Diagnostics;

namespace GimboAir.App.Services;

/// <summary>Pfade vom Handy (mit /) sicher auf den Air-Ordner abbilden: nie darüber hinaus, nie auf eigene Hilfsdateien.</summary>
public static class SafePath
{
    /// <summary>Namen mit diesem Anfang gehören Gimbo Air selbst (halbe Übertragungen, Papierkorb am Handy) und werden nie abgeglichen.</summary>
    public const string Own = ".gimbo";

    private static readonly HashSet<string> Skip = new(StringComparer.OrdinalIgnoreCase) { "desktop.ini", "thumbs.db", ".ds_store" };

    // Gerätenamen, die Windows auch mit Endung nicht als Datei zulässt
    private static readonly HashSet<string> Reserved = new(StringComparer.OrdinalIgnoreCase)
    {
        "CON", "PRN", "AUX", "NUL", "COM1", "COM2", "COM3", "COM4", "COM5", "COM6", "COM7", "COM8", "COM9",
        "LPT1", "LPT2", "LPT3", "LPT4", "LPT5", "LPT6", "LPT7", "LPT8", "LPT9",
    };

    public static bool Ignored(string name) =>
        name.StartsWith(Own, StringComparison.OrdinalIgnoreCase) || name.StartsWith("~$") || Skip.Contains(name);

    /// <summary>Voller Pfad im Ordner oder null, wenn der Pfad unzulässig ist.</summary>
    public static string? Resolve(string root, string? rel)
    {
        if (string.IsNullOrWhiteSpace(rel) || rel.Length > 1024) return null;
        var parts = rel.Split('/');
        foreach (var p in parts)
        {
            if (p.Length == 0 || p == "." || p == ".." || p.EndsWith('.') || p.EndsWith(' ') || Ignored(p)) return null;
            if (p.IndexOfAny(Path.GetInvalidFileNameChars()) >= 0 || p.Contains(':')) return null;
            if (Reserved.Contains(p.Split('.')[0].TrimEnd())) return null;
        }
        var full = Path.GetFullPath(Path.Combine(root, Path.Combine(parts)));
        var baseDir = Path.GetFullPath(root).TrimEnd(Path.DirectorySeparatorChar) + Path.DirectorySeparatorChar;
        return full.StartsWith(baseDir, StringComparison.OrdinalIgnoreCase) ? full : null;
    }

    public static string Relative(string root, string full) => Path.GetRelativePath(root, full).Replace(Path.DirectorySeparatorChar, '/');

    [Conditional("DEBUG")]
    public static void SelfCheck()
    {
        const string r = @"C:\Air";
        Debug.Assert(Resolve(r, "a/b.jpg") == @"C:\Air\a\b.jpg");
        Debug.Assert(Resolve(r, "../x") == null);
        Debug.Assert(Resolve(r, "a/../../x") == null);
        Debug.Assert(Resolve(r, "/x") == null);
        Debug.Assert(Resolve(r, @"a\..\..\x") == null);
        Debug.Assert(Resolve(r, "C:/x") == null);
        Debug.Assert(Resolve(r, "a/.gimbo-part-x") == null);
        Debug.Assert(Resolve(r, "con./x") == null);
        Debug.Assert(Resolve(r, "") == null);
        Debug.Assert(Resolve(r, "a/con.txt") == null);
        Debug.Assert(Resolve(r, "aux") == null);
        Debug.Assert(Resolve(r, "console.txt") == @"C:\Air\console.txt");
    }
}
