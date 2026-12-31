namespace BiblePlanner.Client.Books;

/// <summary>Loaded is null while the book loads.</summary>
public sealed record BookDetailsState(LoadedBookDetailsState? Loaded);

/// <param name="Progress">From 0 to 1.</param>
/// <param name="IsConfirmingUnmarkAll">Whether to ask before the whole book goes back to unread.</param>
/// <param name="Cover">Null until the finales seen are read, and the page looks as it does without a cover.</param>
/// <param name="AreCoverAnimationsEnabled">The person's switch; the system's own setting is for the app to add.</param>
/// <param name="CoverPassages">Without the book's name ("3:15–17"), the finale's only once it was seen.</param>
/// <param name="IsFinalePlaying">Whether the page goes to its top and plays the finale, until EndFinale.</param>
public sealed record LoadedBookDetailsState(
    string BookId,
    string GroupKey,
    string Synopsis,
    IReadOnlyList<ChapterState> Chapters,
    double Progress,
    int ReadPercentage,
    int ReadChaptersCount,
    bool AreAllChaptersRead,
    bool IsFavorite,
    bool IsSynopsisExpanded,
    bool IsConfirmingUnmarkAll,
    BookCoverState? Cover,
    bool AreCoverAnimationsEnabled,
    IReadOnlyList<string> CoverPassages,
    bool IsFinalePlaying);

public sealed record ChapterState(int Number, bool IsRead);

/// <summary>What the book's screen sends the shared code, as the bridge reads it.</summary>
public static class BookDetailsEvents
{
    public static readonly object ToggleFavorite = new { type = "toggleFavorite" };
    public static readonly object ToggleSynopsis = new { type = "toggleSynopsis" };
    public static readonly object ToggleAllChapters = new { type = "toggleAllChapters" };
    public static readonly object ConfirmUnmarkAll = new { type = "confirmUnmarkAll" };
    public static readonly object DismissUnmarkAll = new { type = "dismissUnmarkAll" };
    public static readonly object Back = new { type = "back" };

    /// <summary>The drawing ended, or nothing may move. Never for a cover that isn't drawn yet.</summary>
    public static readonly object EndFinale = new { type = "endFinale" };

    /// <summary>The cover's files are there and can't be drawn, so its finale stays unseen for the next visit.</summary>
    public static readonly object FailCover = new { type = "failCover" };

    /// <summary>A press on the cover, which does nothing before the finale was seen.</summary>
    public static readonly object ReplayFinale = new { type = "replayFinale" };

    public static object OpenChapter(int chapterNumber) => new { type = "openChapter", chapterNumber };

    /// <param name="reference">One of the state's CoverPassages.</param>
    public static object OpenCoverPassage(string reference) => new { type = "openCoverPassage", reference };
}
