namespace BiblePlanner.Client.Reader;

/// <summary>What the reader sends the shared code, as the bridge reads it.</summary>
public static class ReaderEvents
{
    public static readonly object Back = new { type = "back" };
    public static readonly object Retry = new { type = "retry" };
    public static readonly object OpenPrevious = new { type = "openPrevious" };
    public static readonly object OpenNext = new { type = "openNext" };
    public static readonly object OpenAppearance = new { type = "openAppearance" };
    public static readonly object OpenVersions = new { type = "openVersions" };
    public static readonly object Download = new { type = "download" };
    public static readonly object ReachStart = new { type = "reachStart" };
    public static readonly object ReachEnd = new { type = "reachEnd" };
    public static readonly object FinishFocus = new { type = "finishFocus" };

    public static object ToggleRead(string bookId, int chapterNumber) =>
        new { type = "toggleRead", bookId, chapterNumber };

    public static object ShowChapter(string bookId, int chapterNumber) =>
        new { type = "showChapter", bookId, chapterNumber };
}

public static class AppearanceEvents
{
    public static readonly object Dismiss = new { type = "dismiss" };

    /// <summary>While the size is being picked.</summary>
    public static object ChangeFontSize(double fontSize) => new { type = "changeFontSize", fontSize };

    /// <summary>The size it stopped at.</summary>
    public static object CommitFontSize(double fontSize) => new { type = "commitFontSize", fontSize };

    public static object SelectFont(ReaderFont font) => new { type = "selectFont", font };

    public static object SetVerticalReading(bool isEnabled) => new { type = "setVerticalReading", isEnabled };
}
