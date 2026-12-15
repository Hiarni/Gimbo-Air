using System.Text.RegularExpressions;

namespace GimboAir.App.Services;

/// <summary>Liest den eingebauten Changelog: je Version Hauptpunkte und Fehlerbehebungen (wie Gimbo Wall).</summary>
public static partial class ChangelogNotes
{
    public sealed record Entry(string Version, string[] Points, string[] Fixes);

    public static IReadOnlyList<Entry> Load()
    {
        using var stream = typeof(ChangelogNotes).Assembly.GetManifestResourceStream(L.T("Changelog.de.md", "Changelog.en.md"));
        return stream is null ? [] : Parse(new StreamReader(stream).ReadToEnd());
    }

    // Zeilen der Fehler-Tabelle: "| <Abzeichen> | Text |"; Kopf- und Trennzeile haben kein Abzeichen
    [GeneratedRegex(@"^\|\s*<picture>.*?</picture>\s*\|(?<text>.*)\|\s*$")]
    private static partial Regex FixRow();

    public static IReadOnlyList<Entry> Parse(string markdown)
    {
        var entries = new List<Entry>();
        string? version = null;
        List<string> points = [], fixes = [];
        foreach (var raw in markdown.Split('\n'))
        {
            var line = raw.Trim();
            if (line.StartsWith("## ", StringComparison.Ordinal))
            {
                Flush();
                version = line[3..].Trim();
            }
            else if (version is null) continue;
            else if (line.StartsWith("- ", StringComparison.Ordinal)) points.Add(Clean(line[2..]));
            else if (FixRow().Match(line) is { Success: true } row) fixes.Add(Clean(row.Groups["text"].Value));
        }
        Flush();
        return entries;

        void Flush()
        {
            if (version is not null) entries.Add(new Entry(version, [.. points], [.. fixes]));
            points = [];
            fixes = [];
        }
    }

    private static string Clean(string s) => s.Replace("**", "").Replace("`", "").Trim();
}
