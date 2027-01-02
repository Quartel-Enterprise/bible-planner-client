using System.Globalization;
using System.Xml.Linq;
using BiblePlanner.Client.App;

namespace BiblePlanner.Client.Reminders;

/// <summary>A notification to plan with Windows.</summary>
/// <param name="Tag">Its name, one for each date.</param>
/// <param name="Content">What it says and opens, as Windows reads it.</param>
public sealed record ReminderNotification(string Tag, DateTimeOffset At, string Content)
{
    /// <summary>The name of the one of a date.</summary>
    public static string TagOf(DateOnly date) => date.ToString("yyyy-MM-dd", CultureInfo.InvariantCulture);

    /// <summary>The ones still to come: Windows takes none whose hour went by.</summary>
    /// <param name="key">What the buttons that change something carry (<see cref="ReminderKey"/>).</param>
    public static IReadOnlyList<ReminderNotification> From(RemindersState state, AppTexts texts, string key, DateTimeOffset now)
    {
        // In the hours of this PC, each date with its own offset, so a change of the clocks keeps the hour.
        ReminderNotification At(DateTime at, PlannedReminderState planned) => new(
            TagOf(planned.Date),
            new DateTimeOffset(DateTime.SpecifyKind(at, DateTimeKind.Local)),
            ContentOf(planned, texts, key));
        var planned = state.Planned.Select(day => At(day.Date.ToDateTime(state.Time), day));
        // With its date's name too, so it takes the place of the one that was put off.
        if (state.Snoozed is { } snoozed) planned = planned.Append(At(snoozed.Until, snoozed.Reminder));
        return [.. planned.Where(notification => notification.At > now)];
    }

    private static string TitleOf(PlannedReminderState planned, AppTexts texts) => planned switch
    {
        { Message: ReminderMessageKind.KEEP_STREAK, StreakDays: { } days } =>
            texts.Strings.Get("notification_reading_reminder_title_streak", days),
        { Message: ReminderMessageKind.CATCH_UP } => texts.Strings.Get("notification_reading_reminder_title_catch_up"),
        { Message: ReminderMessageKind.COME_BACK } => texts.Strings.Get("notification_reading_reminder_title_come_back"),
        _ => texts.Strings.Get("notification_reading_reminder_title"),
    };

    private static string ContentOf(PlannedReminderState planned, AppTexts texts, string key)
    {
        string AddressOf(ReminderButton button) =>
            new ReminderLink(planned.Plan, planned.WeekNumber, planned.DayNumber, button).ToUri(key).AbsoluteUri;
        XElement Button(string text, ReminderButton button) => new(
            "action",
            new XAttribute("content", texts.Strings.Get(text)),
            new XAttribute("activationType", "protocol"),
            new XAttribute("arguments", AddressOf(button)));
        return new XElement(
            "toast",
            // An address, which opens the app closed too, and the same way once it comes from the Store.
            new XAttribute("activationType", "protocol"),
            new XAttribute("launch", AddressOf(ReminderButton.Open)),
            new XElement(
                "visual",
                new XElement(
                    "binding",
                    new XAttribute("template", "ToastGeneric"),
                    new XElement("text", TitleOf(planned, texts)),
                    new XElement("text", texts.Strings.Get(
                        "notification_reading_reminder_text",
                        texts.Reading(planned.Passages),
                        planned.DayIndex,
                        planned.DayCount)))),
            // Without the key, which couldn't be kept, the two that change something would do nothing.
            new XElement(
                "actions",
                key == "" ? null : Button("notification_reading_reminder_mark_read", ReminderButton.MarkRead),
                Button("notification_reading_reminder_read_now", ReminderButton.Open),
                key == "" ? null : Button("notification_reading_reminder_snooze", ReminderButton.Snooze))).ToString(SaveOptions.DisableFormatting);
    }
}
