using System.Globalization;
using System.Security.Cryptography;
using System.Text;
using BiblePlanner.Client.ReadingPlan;

namespace BiblePlanner.Client.Reminders;

/// <summary>What was pressed in a notification.</summary>
public enum ReminderButton
{
    /// <summary>The notification itself, or "Read now".</summary>
    Open,
    MarkRead,
    Snooze,
}

/// <summary>What pressing a notification is about, in the address Windows starts the app with.</summary>
public sealed record ReminderLink(ReadingPlanType Plan, int WeekNumber, int DayNumber, ReminderButton Button = ReminderButton.Open)
{
    /// <summary>Only this app's: the phones' own is bibleplanner.</summary>
    public const string Scheme = "bibleplanner-windows";

    private const string Host = "reminder";

    /// <summary>Whether it is answered with no window.</summary>
    public bool IsWindowless => Button != ReminderButton.Open;

    /// <param name="key">What only this app knows (<see cref="ReminderKey"/>), which a button that changes something carries.</param>
    public Uri ToUri(string key)
    {
        var day = string.Create(CultureInfo.InvariantCulture, $"{Scheme}://{Host}/{Plan}/{WeekNumber}/{DayNumber}");
        return new Uri(IsWindowless ? $"{day}/{Button}/{key}" : day);
    }

    /// <summary>
    /// Null for any other address. A page can open one too, which may show a day but never mark it: that takes the key.
    /// </summary>
    public static ReminderLink? From(Uri? address, string key)
    {
        if (address is not { IsAbsoluteUri: true, Scheme: Scheme, Host: Host }) return null;
        return address.AbsolutePath.Split('/', StringSplitOptions.RemoveEmptyEntries) switch
        {
            [var plan, var week, var day] => DayOf(plan, week, day),
            [var plan, var week, var day, var button, var given] when IsSame(given, key) => button switch
            {
                nameof(ReminderButton.MarkRead) => DayOf(plan, week, day) is { } link ? link with { Button = ReminderButton.MarkRead } : null,
                nameof(ReminderButton.Snooze) => DayOf(plan, week, day) is { } link ? link with { Button = ReminderButton.Snooze } : null,
                _ => null,
            },
            _ => null,
        };
    }

    private static ReminderLink? DayOf(string plan, string week, string day) =>
        Enum.GetNames<ReadingPlanType>().Contains(plan)
        && int.TryParse(week, NumberStyles.None, CultureInfo.InvariantCulture, out var weekNumber)
        && int.TryParse(day, NumberStyles.None, CultureInfo.InvariantCulture, out var dayNumber)
            ? new ReminderLink(Enum.Parse<ReadingPlanType>(plan), weekNumber, dayNumber)
            : null;

    private static bool IsSame(string given, string key) =>
        key != "" && CryptographicOperations.FixedTimeEquals(Encoding.UTF8.GetBytes(given), Encoding.UTF8.GetBytes(key));
}
