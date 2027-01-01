namespace GimboAir.App.Services;

public enum Direction { FromPhone, ToPhone, Deleted }

/// <summary>Done wird während der Übertragung hochgezählt.</summary>
public sealed class Transfer
{
    public required string Name { get; init; }
    public required Direction Dir { get; init; }
    public required long Total { get; init; }
    public long Done;
    public long Start { get; init; } // schon vorhanden beim Fortsetzen, zählt nicht zur Geschwindigkeit
    public volatile bool Ended; // fertig oder abgebrochen
    public DateTime Time { get; init; } = DateTime.Now;

    public bool Running => !Ended && Total > 0;

    public double Percent => Total > 0 ? Math.Min(100, Interlocked.Read(ref Done) * 100.0 / Total) : 100;

    public double BytesPerSecond => (Interlocked.Read(ref Done) - Start) / Math.Max(0.5, (DateTime.Now - Time).TotalSeconds);
}

/// <summary>Was zuletzt passiert ist (nur im Speicher; die Dateien selbst sind die Wahrheit).</summary>
public static class Activity
{
    private static readonly List<Transfer> Items = [];
    public static string? LastDevice { get; private set; }
    public static DateTime? LastSeen { get; private set; }
    /// <summary>Handy gerade da? Seine Warte-Anfrage bleibt bis 4 min offen, erst danach meldet es sich wieder.</summary>
    public static bool Connected => LastSeen is { } t && DateTime.Now - t < TimeSpan.FromMinutes(5);
    /// <summary>Beginnt bei der Uhrzeit statt bei 0: nach einem Neustart hielte das Handy eine zufällig gleiche Zahl sonst für „nichts geändert“.</summary>
    public static long Rev = DateTimeOffset.UtcNow.ToUnixTimeMilliseconds();

    public static void Seen(string device)
    {
        LastDevice = device;
        LastSeen = DateTime.Now;
    }

    /// <summary>Entkoppelt: nicht weiter als verbunden zeigen.</summary>
    public static void Forget(string device)
    {
        if (LastDevice == device) (LastDevice, LastSeen) = (null, null);
    }

    public static Transfer Add(string name, Direction dir, long total, long done = 0)
    {
        var t = new Transfer { Name = name, Dir = dir, Total = total, Done = done, Start = done, Ended = total == 0 };
        Interlocked.Increment(ref Moves);
        lock (Items)
        {
            Items.Insert(0, t);
            // Nur Fertiges fällt heraus: ein großes Video, das neben vielen Fotos läuft, bleibt im Fortschritt und hält das Update zurück
            if (Items.Count > 30 && Items.FindLastIndex(x => !x.Running) is var old and >= 0) Items.RemoveAt(old);
        }
        return t;
    }

    public static void Remove(Transfer t)
    {
        lock (Items) Items.Remove(t);
    }

    public static Transfer[] Recent(int n)
    {
        lock (Items) return Items.Take(n).ToArray();
    }

    public static Transfer? Current()
    {
        lock (Items) return Items.FirstOrDefault(t => t.Running);
    }

    /// <summary>Zählt jede begonnene Übertragung und Löschung: bleibt die Zahl stehen, ist Ruhe.</summary>
    public static int Moves;

    /// <summary>Fertig übertragene Dateien seit dem Start (für „3 fertig“ im Fortschritt; der Verlauf hält nur die letzten 30).</summary>
    public static int Finished;

    /// <summary>„Verlauf leeren“: nur Fertiges, laufende Übertragungen bleiben sichtbar.</summary>
    public static void Clear()
    {
        lock (Items) Items.RemoveAll(t => !t.Running);
    }

    public static string Size(double b) => b switch
    {
        < 1 << 20 => $"{b / 1024.0:0} KB",
        < 1 << 30 => $"{b / 1048576.0:0.0} MB",
        _ => $"{b / 1073741824.0:0.0} GB",
    };
}
