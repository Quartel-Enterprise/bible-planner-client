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

/// <summary>Version is null when the Microsoft Store doesn't tell the one it has.</summary>
public sealed record InAppUpdateState(string? Version);

/// <summary>A dialog that only asks says it opened with a state of nothing.</summary>
public sealed record EmptyState;

/// <summary>What was past what is free.</summary>
public enum ProLimitReason
{
    CHAPTER_STUDY_LIMIT,
    CHAPTER_LISTENING_LIMIT,
    CHAPTER_LISTENING_FREE_LIMIT,
    CHAPTER_LISTENING_PRO_ONLY,
    HIGHLIGHT_CUSTOM_COLOR,
    SHARE_IMAGE_STYLE,
}

public sealed record ProLimitState(ProLimitReason Reason)
{
    /// <summary>The names of the title, of the message and of the answer that closes it, as Android's teaser has them.</summary>
    public (string Title, string Body, string Dismiss) TextNames => Reason switch
    {
        ProLimitReason.CHAPTER_STUDY_LIMIT => (
            "paywall_teaser_chapter_study_limit_title",
            "paywall_teaser_chapter_study_limit_body",
            "paywall_teaser_chapter_study_limit_dismiss"),
        ProLimitReason.HIGHLIGHT_CUSTOM_COLOR => (
            "paywall_teaser_highlight_custom_color_title",
            "paywall_teaser_highlight_custom_color_body",
            "paywall_teaser_highlight_custom_color_dismiss"),
        ProLimitReason.SHARE_IMAGE_STYLE => (
            "paywall_teaser_share_image_style_title",
            "paywall_teaser_share_image_style_body",
            "paywall_teaser_share_image_style_dismiss"),
        ProLimitReason.CHAPTER_LISTENING_LIMIT => (
            "paywall_teaser_chapter_listening_limit_title",
            "paywall_teaser_chapter_listening_limit_body",
            "paywall_teaser_chapter_listening_limit_dismiss"),
        ProLimitReason.CHAPTER_LISTENING_FREE_LIMIT => (
            "paywall_teaser_chapter_listening_limit_title",
            "paywall_teaser_chapter_listening_limit_body_free",
            "paywall_teaser_chapter_listening_limit_dismiss"),
        _ => (
            "paywall_teaser_chapter_listening_pro_only_title",
            "paywall_teaser_chapter_listening_pro_only_body",
            "paywall_teaser_chapter_listening_limit_dismiss"),
    };
}
