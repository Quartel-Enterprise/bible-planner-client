namespace BiblePlanner.Client.Books;

/// <summary>Loaded is null while the book loads.</summary>
public sealed record BookDetailsState(LoadedBookDetailsState? Loaded);

/// <param name="Progress">From 0 to 1.</param>
/// <param name="IsConfirmingUnmarkAll">Whether to ask before the whole book goes back to unread.</param>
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
    bool IsConfirmingUnmarkAll);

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

    public static object OpenChapter(int chapterNumber) => new { type = "openChapter", chapterNumber };
}
