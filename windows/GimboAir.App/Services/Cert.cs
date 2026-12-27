using System.Security.Cryptography;
using System.Security.Cryptography.X509Certificates;
using System.Text;

namespace GimboAir.App.Services;

/// <summary>Eigenes Zertifikat im Speicher des Benutzers (Schlüssel von Windows geschützt); das Handy merkt sich beim Koppeln den Fingerabdruck und spricht nur mit genau diesem PC.</summary>
public static class Cert
{
    private const string Subject = "CN=Gimbo Air";

    public static X509Certificate2 LoadOrCreate()
    {
        using var store = new X509Store(StoreName.My, StoreLocation.CurrentUser);
        store.Open(OpenFlags.ReadWrite);
        var found = store.Certificates.OfType<X509Certificate2>()
            .Where(c => c.Subject == Subject && c.HasPrivateKey && c.NotAfter > DateTime.Now.AddDays(30))
            .OrderByDescending(c => c.NotAfter).FirstOrDefault();
        if (found != null) return found;
        using var key = ECDsa.Create(ECCurve.NamedCurves.nistP256);
        var req = new CertificateRequest(Subject, key, HashAlgorithmName.SHA256);
        using var tmp = req.CreateSelfSigned(DateTimeOffset.Now.AddDays(-1), DateTimeOffset.Now.AddYears(20));
        // Neu laden mit dauerhaftem Schlüssel, sonst kann Windows (SChannel) damit kein TLS
        var cert = X509CertificateLoader.LoadPkcs12(tmp.Export(X509ContentType.Pfx), null,
            X509KeyStorageFlags.PersistKeySet | X509KeyStorageFlags.UserKeySet);
        store.Add(cert);
        return cert;
    }

    public static string Fingerprint(X509Certificate2 cert) => Convert.ToHexStringLower(SHA256.HashData(cert.RawData));

    /// <summary>
    /// Zahl zum Vergleichen beim Koppeln; das Handy rechnet sie gleich aus dem Fingerabdruck, den es sieht: sitzt jemand dazwischen, passen die Zahlen nicht.
    /// Der Zufall des PCs kommt erst, nachdem sich das Handy auf seinen Schlüssel festgelegt hat: sonst ließe sich ein Schlüssel suchen, der dieselbe Zahl ergibt.
    /// </summary>
    public static string PairCode(string fingerprint, string token, string nonce)
    {
        var h = SHA256.HashData(Encoding.UTF8.GetBytes(fingerprint + ":" + token + ":" + nonce));
        var n = (((uint)h[0] << 24) | ((uint)h[1] << 16) | ((uint)h[2] << 8) | h[3]) % 1_000_000;
        return n.ToString("000000").Insert(3, " ");
    }

    /// <summary>Wirft, wenn die Zahl anders gerechnet wird als am Handy (dort prüft PairTest dieselben Werte; läuft mit --selfcheck).</summary>
    public static void SelfCheck()
    {
        if (PairCode("ab12", "schluessel", "zufall") != "313 372") throw new InvalidOperationException("PairCode");
    }
}
