using BiblePlanner.Client.App;
using BiblePlanner.Client.Localization;

namespace BiblePlanner.Client.Completion;

/// <summary>The day whose last chapter was just read, null while it loads.</summary>
public sealed record CompletionState(CompletedDayState? Day);

/// <param name="Study">What its study's button offers, null while that loads.</param>
/// <param name="ReminderOffer">The reading reminder, for who doesn't have it on yet; null for nothing to say about it.</param>
public sealed record CompletedDayState(
    DayTiming Timing,
    DateOnly? PlannedReadDate,
    string Reading,
    int ChapterCount,
    CompletedStudyState? Study,
    ReminderOfferState? ReminderOffer);

public enum DayTiming
{
    ON_TIME,
    OVERDUE,
    EARLY,
}

/// <summary>The numbers are null when they count for nothing.</summary>
public sealed record CompletedStudyState(CompletedStudyKind Kind, int? RemainingFree, int? FreeLimit);

public enum CompletedStudyKind
{
    Free,
    Exhausted,
    Pro,
}

/// <param name="Time">When it comes, null when it was not allowed.</param>
public sealed record ReminderOfferState(ReminderOfferKind Kind, TimeOnly? Time);

public enum ReminderOfferKind
{
    Offered,
    TurnedOn,
    NotAllowed,
}

public static class CompletionEvents
{
    public static readonly object OpenStudy = new { type = "openStudy" };
    public static readonly object NeverShowAgain = new { type = "neverShowAgain" };
    public static readonly object AcceptReminder = new { type = "acceptReminder" };
    public static readonly object DeclineReminder = new { type = "declineReminder" };
    public static readonly object Close = new { type = "close" };
}

public enum CompletionMessage
{
    OFFLINE,
    NEVER_SHOW_CONFIRMATION,
}

/// <summary>What happens once: something to say, or the reader's banner being done.</summary>
public sealed record CompletionAction(string Type, CompletionMessage? Message = null)
{
    public const string Dismiss = "dismiss";

    /// <summary>Null when there is nothing to say.</summary>
    public AppNotice? ToNotice(AppStrings strings) => Message switch
    {
        CompletionMessage.OFFLINE => AppNotice.Error(strings.Get("day_reading_complete_offline_message")),
        CompletionMessage.NEVER_SHOW_CONFIRMATION =>
            AppNotice.Success(strings.Get("day_reading_complete_never_show_confirmation")),
        _ => null,
    };
}
