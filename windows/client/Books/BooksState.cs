namespace BiblePlanner.Client.Books;

/// <summary>Loaded is null while the books load.</summary>
public sealed record BooksState(LoadedBooksState? Loaded);

/// <param name="ShowsGroups">False while a search, filter or sort is active, which show FilteredBooks as one list.</param>
/// <param name="HighlightQuery">The part of the names to mark.</param>
/// <param name="SortOrder">Null for the Bible's own order.</param>
public sealed record LoadedBooksState(
    TestamentFilter Testament,
    string SearchQuery,
    string HighlightQuery,
    SearchCorrectionState? SearchCorrection,
    ReferenceNoticeState? ReferenceNotice,
    bool ShowsGroups,
    IReadOnlyList<BookGroupState> Groups,
    IReadOnlyList<BookState> FilteredBooks,
    IReadOnlyList<BookFilter> Filters,
    NameSortOrder? SortOrder,
    BookLayout Layout);

public sealed record BookGroupState(string Key, IReadOnlyList<BookState> Books);

/// <param name="Progress">From 0 to 1.</param>
public sealed record BookState(
    string Id,
    string Name,
    string ChapterProgressText,
    double Progress,
    string PercentageText,
    bool IsCompleted,
    bool IsFavorite);

public sealed record SearchCorrectionState(
    string ShownName,
    string TypedQuery,
    IReadOnlyList<SearchSuggestionState> Suggestions);

public sealed record SearchSuggestionState(string BookId, string Name);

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
