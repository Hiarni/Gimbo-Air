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

    /// <summary>Ein Ordner ist der andere oder liegt darin (z. B. Kamera-Ordner im Air-Ordner: Fotos kämen zurück aufs Handy).</summary>
    public static bool Overlap(string a, string b) => Inside(a, b) || Inside(b, a);

    private static bool Inside(string parent, string child)
    {
        var r = Path.GetRelativePath(parent, child);
        return r == "." || !(r == ".." || r.StartsWith(".." + Path.DirectorySeparatorChar) || Path.IsPathRooted(r));
    }

    /// <summary>Wirft, wenn der Schutz nicht hält. Läuft bei jedem Debug-Start und im Bau bei GitHub („Gimbo Air.exe --selfcheck“).</summary>
    public static void SelfCheck()
    {
        const string r = @"C:\Air";
        (string? Rel, string? Expected)[] cases =
        [
            ("a/b.jpg", @"C:\Air\a\b.jpg"), ("console.txt", @"C:\Air\console.txt"),
            ("../x", null), ("a/../../x", null), ("/x", null), (@"a\..\..\x", null), ("C:/x", null), ("a/.gimbo-part-x", null),
            ("con./x", null), ("", null), (null, null), ("a/con.txt", null), ("aux", null), ("a/b.", null), ("a /b", null), ("a/b ", null),
        ];
        foreach (var (rel, expected) in cases)
            if (Resolve(r, rel) != expected) throw new InvalidOperationException($"SafePath: „{rel}“ ergibt „{Resolve(r, rel)}“ statt „{expected}“");
        (string, string, bool)[] overlaps = [(@"C:\Air", @"C:\Air\Kamera", true), (@"C:\Bilder\Kamera", @"C:\Bilder", true), (@"C:\Air", @"C:\Air", true), (@"C:\Air", @"C:\AirKamera", false), (@"C:\Air", @"D:\Air", false)];
        foreach (var (a, b, want) in overlaps)
            if (Overlap(a, b) != want) throw new InvalidOperationException($"SafePath.Overlap({a}, {b}) ist nicht {want}");
    }
}
