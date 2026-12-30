namespace BiblePlanner.Client.App;

public enum NoticeKind
{
    /// <summary>Neither went wrong nor did what the person asked for.</summary>
    Information,
    Success,
    Error,
}

/// <summary>What the app says for a moment over the bottom of its window.</summary>
public sealed record AppNotice(NoticeKind Kind, string Text)
{
    public static AppNotice Information(string text) => new(NoticeKind.Information, text);

    public static AppNotice Success(string text) => new(NoticeKind.Success, text);

    public static AppNotice Error(string text) => new(NoticeKind.Error, text);
}
