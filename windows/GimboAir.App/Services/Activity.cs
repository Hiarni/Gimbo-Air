namespace GimboAir.App.Services;

public enum Direction { FromPhone, ToPhone, Deleted }

/// <summary>Eine Übertragung für Flyout und Tooltip. Done wird während der Übertragung hochgezählt.</summary>
public sealed class Transfer
{
    public required string Name { get; init; }
    public required Direction Dir { get; init; }
    public required long Total { get; init; }
    public long Done;
    public DateTime Time { get; init; } = DateTime.Now;
}

/// <summary>Was zuletzt passiert ist (nur im Speicher; die Dateien selbst sind die Wahrheit).</summary>
public static class Activity
{
    private static readonly List<Transfer> Items = [];
    public static string? LastDevice { get; private set; }
    public static DateTime? LastSeen { get; private set; }
    public static long Rev;

    public static void Seen(string device)
    {
        LastDevice = device;
        LastSeen = DateTime.Now;
    }

    public static Transfer Add(string name, Direction dir, long total)
    {
        var t = new Transfer { Name = name, Dir = dir, Total = total };
        lock (Items)
        {
            Items.Insert(0, t);
            if (Items.Count > 30) Items.RemoveAt(Items.Count - 1);
        }
        return t;
    }

    public static Transfer[] Recent(int n)
    {
        lock (Items) return Items.Take(n).ToArray();
    }
}
