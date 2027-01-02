using System.Text.Json;
using BiblePlanner.Client.Bridge;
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

/// <summary>The one put off, which comes at an hour of its own.</summary>
/// <param name="Until">By the clock on the wall of this PC.</param>
public sealed record SnoozedReminderState(DateTime Until, PlannedReminderState Reminder);

/// <summary>The notifications Windows has to have planned, in place of any other.</summary>
/// <param name="Snoozed">Null with none put off.</param>
/// <param name="UnreadDates">Of the ones already shown, the only ones that stay; null leaves them all.</param>
public sealed record RemindersState(
    TimeOnly Time,
    IReadOnlyList<PlannedReminderState> Planned,
    SnoozedReminderState? Snoozed,
    IReadOnlyList<DateOnly>? UnreadDates);

/// <summary>A button that needs no window did its work, and the state already has what it changed.</summary>
public sealed record RemindersAction(string Type, PressedButtonState? Press)
{
    private const string Answered = "answered";

    /// <summary>The button it was, null for any other action.</summary>
    public static ReminderLink? AnsweredBy(JsonElement action) =>
        action.Deserialize<RemindersAction>(BridgeJson.Options) is { Type: Answered, Press: { } press } ? press.ToLink() : null;
}

/// <summary>A button as it was told (<see cref="ReminderEvents.Press"/>).</summary>
public sealed record PressedButtonState(string Type, ReadingPlanType Plan, int WeekNumber, int DayNumber)
{
    public ReminderLink ToLink() => new(Plan, WeekNumber, DayNumber, ReminderEvents.ButtonOf(Type));
}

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

    /// <summary>A notification was clicked, or one of its buttons.</summary>
    public static object Press(ReminderLink link) => new
    {
        type = NameOf(link.Button),
        plan = link.Plan,
        weekNumber = link.WeekNumber,
        dayNumber = link.DayNumber,
    };

    internal static ReminderButton ButtonOf(string name) =>
        Enum.GetValues<ReminderButton>().First(button => NameOf(button) == name);

    private static string NameOf(ReminderButton button) => button switch
    {
        ReminderButton.MarkRead => "markRead",
        ReminderButton.Snooze => "snooze",
        _ => "openDay",
    };

    public static object SetOn(bool isOn) => new { type = "setOn", isOn };

    public static object SetTime(TimeOnly time) =>
        new { type = "setTime", time = time.ToString("HH:mm", System.Globalization.CultureInfo.InvariantCulture) };
}
