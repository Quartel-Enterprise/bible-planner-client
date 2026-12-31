namespace BiblePlanner.Client.Studies;

/// <summary>What the studies send the shared code, as the bridge reads it.</summary>
public static class StudyEvents
{
    /// <summary>Opens the day's study that exists, or generates it.</summary>
    public static readonly object Open = new { type = "open" };

    /// <summary>The day's page showed that its study is ready.</summary>
    public static readonly object Seen = new { type = "seen" };

    /// <summary>Generates the chapter's study.</summary>
    public static readonly object Generate = new { type = "generate" };

    public static readonly object Retry = new { type = "retry" };
    public static readonly object ShareKeyVerse = new { type = "shareKeyVerse" };
    public static readonly object Back = new { type = "back" };

    /// <summary>Opens the chat about the study.</summary>
    public static readonly object AskAi = new { type = "askAi" };

    public static object OpenSection(int index) => new { type = "openSection", index };

    public static object OpenReference(int index) => new { type = "openReference", index };
}
