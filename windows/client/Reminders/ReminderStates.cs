using BiblePlanner.Client.ReadingPlan;

namespace BiblePlanner.Client.Reminders;

/// <summary>What the notification says besides the reading.</summary>
public enum ReminderMessageKind
{
    TODAY,
    KEEP_STREAK,
    CATCH_UP,
    COME_BACK,
}

/// <param name="DayIndex">Which day of the plan it is, from 1.</param>
/// <param name="StreakDays">Null for every message but the streak's.</param>
public sealed record PlannedReminderState(
    DateOnly Date,
    ReadingPlanType Plan,
    int WeekNumber,
    int DayNumber,
    IReadOnlyList<PassageState> Passages,
    int DayIndex,
    int DayCount,
    ReminderMessageKind Message,
    int? StreakDays);

/// <summary>The notifications Windows has to have planned, in place of any other.</summary>
/// <param name="UnreadDates">Of the ones already shown, the only ones that stay; null leaves them all.</param>
public sealed record RemindersState(
    TimeOnly Time,
    IReadOnlyList<PlannedReminderState> Planned,
    IReadOnlyList<DateOnly>? UnreadDates);

/// <param name="IsBlocked">Whether Windows doesn't show this app's notifications.</param>
public sealed record ReadingReminderState(bool IsOn, TimeOnly Time, bool IsBlocked);

public sealed record ReadingReminderAction(string Type)
{
    public const string OpenSettings = "openSettings";
}

public static class ReminderEvents
{
    public static readonly object OpenSettings = new { type = "openSettings" };

    /// <summary>The window is in front again, perhaps back from Windows' settings.</summary>
    public static readonly object Resume = new { type = "resume" };

    public static readonly object Dismiss = new { type = "dismiss" };

    /// <summary>Whether Windows shows this app's notifications.</summary>
    public static object SetAllowed(bool isAllowed) => new { type = "setAllowed", isAllowed };

    /// <summary>A notification was clicked.</summary>
    public static object OpenDay(ReminderLink link) =>
        new { type = "openDay", plan = link.Plan, weekNumber = link.WeekNumber, dayNumber = link.DayNumber };

    public static object SetOn(bool isOn) => new { type = "setOn", isOn };

    public static object SetTime(TimeOnly time) =>
        new { type = "setTime", time = time.ToString("HH:mm", System.Globalization.CultureInfo.InvariantCulture) };
}
