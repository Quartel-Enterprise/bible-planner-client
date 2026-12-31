using BiblePlanner.Client.Search;

namespace BiblePlanner.Client.Books;

/// <summary>Loaded is null while the books load.</summary>
public sealed record BooksState(LoadedBooksState? Loaded);

/// <param name="ShowsGroups">False while a search, filter or sort is active, which show FilteredBooks as one list.</param>
/// <param name="HighlightQuery">The part of the names to mark.</param>
/// <param name="SortOrder">Null for the Bible's own order.</param>
/// <param name="AreCoverAnimationsEnabled">The person's switch; the system's own setting is for the app to add.</param>
public sealed record LoadedBooksState(
    TestamentFilter Testament,
    string SearchQuery,
    string HighlightQuery,
    SearchCorrectionState? SearchCorrection,
    IReadOnlyList<BookPassageState> Passages,
    ReferenceNoticeState? ReferenceNotice,
    bool ShowsGroups,
    IReadOnlyList<BookGroupState> Groups,
    IReadOnlyList<BookState> FilteredBooks,
    IReadOnlyList<BookFilter> Filters,
    NameSortOrder? SortOrder,
    BookLayout Layout,
    bool AreCoverAnimationsEnabled);

public sealed record BookGroupState(string Key, IReadOnlyList<BookState> Books);

/// <param name="Progress">From 0 to 1.</param>
/// <param name="Cover">Null until the finales seen are read, and the book keeps its icon meanwhile.</param>
public sealed record BookState(
    string Id,
    string Name,
    string ChapterProgressText,
    double Progress,
    string PercentageText,
    bool IsCompleted,
    bool IsFavorite,
    BookCoverState? Cover);

/// <param name="ReadShare">How much of the cover is colored, from the bottom: 0 to 1.</param>
/// <param name="IsFinaleVisible">Only once the finale was seen; until then the list must not give it away.</param>
public sealed record BookCoverState(double ReadShare, bool IsCheckVisible, bool IsFinaleVisible);

/// <summary>A passage the search names, like "gn 1:13". VerseText is only there when TextStatus is Loaded.</summary>
public sealed record BookPassageState(
    string Title,
    int ChapterNumber,
    int ChapterCount,
    bool IsChapterRead,
    PassageTextStatus TextStatus,
    string? VerseText);

/// <summary>Unavailable needs a Bible version downloaded; Hidden is a verse a downloaded one has no text of.</summary>
public enum PassageTextStatus
{
    WholeChapter,
    Loading,
    Unavailable,
    Hidden,
    Loaded,
}

/// <summary>A search for a chapter or, with a VerseNumber, a verse that doesn't exist; Count is how many do.</summary>
public sealed record ReferenceNoticeState(string BookName, int ChapterNumber, int? VerseNumber, int Count);

public enum TestamentFilter
{
    All,
    OldTestament,
    NewTestament,
}

public enum BookFilter
{
    OnlyRead,
    OnlyUnread,
    Favorites,
}

public enum NameSortOrder
{
    AlphabeticalAscending,
    AlphabeticalDescending,
}

/// <summary>The list, then the grids from the largest cards to the smallest.</summary>
public enum BookLayout
{
    List,
    Grid,
    GridMedium,
    GridDense,
}

/// <summary>What happens once on the Books screen, named by its type.</summary>
public sealed record BooksAction(string Type)
{
    public const string ScrollToTop = "scrollToTop";
}
