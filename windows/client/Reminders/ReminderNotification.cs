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
    public static IReadOnlyList<ReminderNotification> From(RemindersState state, AppTexts texts, DateTimeOffset now) =>
    [
        .. state.Planned
            // In the hours of this PC, each date with its own offset, so a change of the clocks keeps the hour.
            .Select(planned => new ReminderNotification(
                TagOf(planned.Date),
                new DateTimeOffset(planned.Date.ToDateTime(state.Time, DateTimeKind.Local)),
                ContentOf(planned, texts)))
            .Where(notification => notification.At > now),
    ];

    private static string TitleOf(PlannedReminderState planned, AppTexts texts) => planned switch
    {
        { Message: ReminderMessageKind.KEEP_STREAK, StreakDays: { } days } =>
            texts.Strings.Get("notification_reading_reminder_title_streak", days),
        { Message: ReminderMessageKind.CATCH_UP } => texts.Strings.Get("notification_reading_reminder_title_catch_up"),
        { Message: ReminderMessageKind.COME_BACK } => texts.Strings.Get("notification_reading_reminder_title_come_back"),
        _ => texts.Strings.Get("notification_reading_reminder_title"),
    };

    private static string ContentOf(PlannedReminderState planned, AppTexts texts) => new XElement(
        "toast",
        // An address, which opens the app closed too, and the same way once it comes from the Store.
        new XAttribute("activationType", "protocol"),
        new XAttribute("launch", new ReminderLink(planned.Plan, planned.WeekNumber, planned.DayNumber).ToUri().AbsoluteUri),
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
                    planned.DayCount))))).ToString(SaveOptions.DisableFormatting);
}
