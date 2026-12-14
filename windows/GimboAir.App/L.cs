using System.Globalization;

namespace GimboAir.App;

/// <summary>Deutsch bei deutscher Windows-Sprache, sonst Englisch.</summary>
public static class L
{
    private static readonly bool De = CultureInfo.CurrentUICulture.TwoLetterISOLanguageName == "de";

    public static string T(string de, string en) => De ? de : en;
}
