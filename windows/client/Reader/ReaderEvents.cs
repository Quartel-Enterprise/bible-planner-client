namespace BiblePlanner.Client.Reader;

/// <summary>A point in a verse's text, where the shared code finds the word.</summary>
public sealed record WordPosition(int VerseNumber, int Offset);

/// <summary>Where in the reader the study was asked for.</summary>
public enum StudyEntry
{
    TOP_BAR,
    CHAPTER_END,
}

/// <summary>What a click does to the verses already selected.</summary>
public enum VersePick
{
    /// <summary>Leaves the clicked one alone, or nothing when it already was.</summary>
    ONLY,

    /// <summary>Adds it, or takes it out.</summary>
    TOGGLE,

    /// <summary>Goes up to it: the verses, or the phrase being selected.</summary>
    RANGE,
}

/// <summary>What the reader sends the shared code, as the bridge reads it.</summary>
public static class ReaderEvents
{
    public static readonly object Back = new { type = "back" };
    public static readonly object Retry = new { type = "retry" };
    public static readonly object OpenPrevious = new { type = "openPrevious" };
    public static readonly object OpenNext = new { type = "openNext" };
    public static readonly object OpenAppearance = new { type = "openAppearance" };
    public static readonly object OpenVersions = new { type = "openVersions" };
    public static readonly object OpenAnnotations = new { type = "openAnnotations" };
    public static readonly object Download = new { type = "download" };
    public static readonly object ReadDownloaded = new { type = "readDownloaded" };
    public static readonly object ConnectionFixed = new { type = "connectionFixed" };
    public static readonly object ReachStart = new { type = "reachStart" };
    public static readonly object ReachEnd = new { type = "reachEnd" };
    public static readonly object FinishFocus = new { type = "finishFocus" };
    public static readonly object DismissCompletion = new { type = "dismissCompletion" };
    public static readonly object DismissRuler = new { type = "dismissRuler" };

    /// <summary>One line less or more of the reading ruler.</summary>
    public static object StepRuler(int delta) => new { type = "stepRuler", delta };

    public static object ToggleRead(string bookId, int chapterNumber) =>
        new { type = "toggleRead", bookId, chapterNumber };

    /// <summary>Marks a chapter heard to its end, and never the other way around.</summary>
    public static object MarkHeard(string bookId, int chapterNumber) =>
        new { type = "markHeard", bookId, chapterNumber };

    public static object ShowChapter(string bookId, int chapterNumber) =>
        new { type = "showChapter", bookId, chapterNumber };

    /// <summary>A click on the verse's number, which names no word.</summary>
    /// <param name="pick">Null for a finger, which adds as on a phone.</param>
    public static object ClickVerse(string bookId, int chapterNumber, int verseNumber, VersePick? pick) =>
        new { type = "clickVerse", bookId, chapterNumber, verseNumber, pick };

    /// <summary>A click on the text.</summary>
    /// <param name="pick">Null for a finger, which adds as on a phone.</param>
    public static object ClickWord(string bookId, int chapterNumber, WordPosition position, VersePick? pick) =>
        new { type = "clickWord", bookId, chapterNumber, position, pick };

    /// <summary>A double click, which selects the word alone.</summary>
    public static object HoldWord(string bookId, int chapterNumber, WordPosition position) =>
        new { type = "holdWord", bookId, chapterNumber, position };

    /// <summary>While the mouse drags from the start.</summary>
    public static object DragPhrase(string bookId, int chapterNumber, WordPosition start, WordPosition end) =>
        new { type = "dragPhrase", bookId, chapterNumber, start, end };

    public static object OpenStudy(string bookId, int chapterNumber, StudyEntry source) =>
        new { type = "openStudy", bookId, chapterNumber, source };

    public static object OpenNote(string bookId, int chapterNumber, int verseNumber) =>
        new { type = "openNote", bookId, chapterNumber, verseNumber };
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

    public static object SetNoteIcon(bool isEnabled) => new { type = "setNoteIcon", isEnabled };

    public static object SetRuler(bool isEnabled) => new { type = "setRuler", isEnabled };
}
