using System.Globalization;
using BiblePlanner.Client.ReadingPlan;

namespace BiblePlanner.Client.Reminders;

/// <summary>The day a notification opens, in the address Windows starts the app with when it is clicked.</summary>
public sealed record ReminderLink(ReadingPlanType Plan, int WeekNumber, int DayNumber)
{
    /// <summary>Only this app's: the phones' own is bibleplanner.</summary>
    public const string Scheme = "bibleplanner-windows";

    private const string Host = "reminder";

    public Uri ToUri() => new(string.Create(CultureInfo.InvariantCulture, $"{Scheme}://{Host}/{Plan}/{WeekNumber}/{DayNumber}"));

    /// <summary>Null for any other address, since a page can open one too.</summary>
    public static ReminderLink? From(Uri? address)
    {
        if (address is not { IsAbsoluteUri: true, Scheme: Scheme, Host: Host }) return null;
        return address.AbsolutePath.Split('/', StringSplitOptions.RemoveEmptyEntries) is [var plan, var week, var day]
            && Enum.GetNames<ReadingPlanType>().Contains(plan)
            && int.TryParse(week, NumberStyles.None, CultureInfo.InvariantCulture, out var weekNumber)
            && int.TryParse(day, NumberStyles.None, CultureInfo.InvariantCulture, out var dayNumber)
            ? new ReminderLink(Enum.Parse<ReadingPlanType>(plan), weekNumber, dayNumber)
            : null;
    }
}
