namespace BiblePlanner.Client.Dialogs;

/// <summary>InitialDate is null while it loads.</summary>
public sealed record StartDateState(DateOnly? InitialDate);

/// <summary>IsSignedIn is null once the question was answered.</summary>
public sealed record DeleteProgressState(DeleteProgressStatus Status, bool? IsSignedIn);

public enum DeleteProgressStatus
{
    Asking,
    Deleting,
    Deleted,
}

public sealed record NotesLimitState(int MaxFreeNotesAmount, NotesLimitType Type);

public enum NotesLimitType
{
    DAY,
    VERSE,
}

/// <summary>A dialog that only asks says it opened with a state of nothing.</summary>
public sealed record EmptyState;

/// <summary>What was past what is free.</summary>
public enum ProLimitReason
{
    CHAPTER_STUDY_LIMIT,
    CHAPTER_LISTENING_LIMIT,
    CHAPTER_LISTENING_FREE_LIMIT,
    CHAPTER_LISTENING_PRO_ONLY,
}

public sealed record ProLimitState(ProLimitReason Reason)
{
    /// <summary>The names of the title and of the message.</summary>
    public (string Title, string Body) TextNames => Reason switch
    {
        ProLimitReason.CHAPTER_STUDY_LIMIT => (
            "paywall_teaser_chapter_study_limit_title",
            "paywall_teaser_chapter_study_limit_body"),
        ProLimitReason.CHAPTER_LISTENING_LIMIT => (
            "paywall_teaser_chapter_listening_limit_title",
            "paywall_teaser_chapter_listening_limit_body"),
        ProLimitReason.CHAPTER_LISTENING_FREE_LIMIT => (
            "paywall_teaser_chapter_listening_limit_title",
            "paywall_teaser_chapter_listening_limit_body_free"),
        _ => (
            "paywall_teaser_chapter_listening_pro_only_title",
            "paywall_teaser_chapter_listening_pro_only_body"),
    };
}
