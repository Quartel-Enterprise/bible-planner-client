namespace BiblePlanner.Client.Books;

/// <summary>What the Books screen sends the shared code, as the bridge reads it.</summary>
public static class BooksEvents
{
    public static readonly object OpenFilters = new { type = "openFilters" };
    public static readonly object DismissFilters = new { type = "dismissFilters" };
    public static readonly object OpenSort = new { type = "openSort" };
    public static readonly object DismissSort = new { type = "dismissSort" };
    public static readonly object SubmitSearch = new { type = "submitSearch" };

    public static object Search(string query) => new { type = "search", query };

    public static object SelectSuggestion(string bookId) => new { type = "selectSuggestion", bookId };

    public static object SelectTestament(TestamentFilter testament) => new { type = "selectTestament", testament };

    public static object ToggleFilter(BookFilter filter) => new { type = "toggleFilter", filter };

    public static object SelectSortOrder(NameSortOrder sortOrder) => new { type = "selectSortOrder", sortOrder };

    public static object SelectLayout(BookLayout layout) => new { type = "selectLayout", layout };

    public static object OpenBook(string bookId) => new { type = "openBook", bookId };

    public static object OpenPassage(string title) => new { type = "openPassage", title };

    public static object ToggleFavorite(string bookId) => new { type = "toggleFavorite", bookId };
}
