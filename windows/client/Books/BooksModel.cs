using System.Collections.ObjectModel;
using BiblePlanner.Client.App;
using BiblePlanner.Client.Search;

namespace BiblePlanner.Client.Books;

/// <summary>The Books screen: draws nothing, only turns the shared state into what the page binds to.</summary>
public sealed class BooksModel(Func<object, Task> send) : Observable
{
    // Not a key of the shared code's groups.
    private const string ResultsKey = "";

    private readonly EchoedText _echoedSearch = new();
    private LoadedBooksState? _state;
    private AppTexts? _texts;
    private TestamentFilter? _requestedTestament;
    private bool _isLoaded;
    private bool _isEmpty;
    private bool _showsGroups;
    private string _search = "";
    private string _correction = "";
    private string _notice = "";
    private TestamentFilter _testament;
    private BookLayout _layout;
    private NameSortOrder? _sortOrder;
    private IReadOnlyList<BookFilter> _filters = [];
    private IReadOnlyList<SearchSuggestionState> _suggestions = [];
    private IReadOnlyList<PassageItem> _passages = [];

    /// <summary>A state arrived, after the properties took what it says.</summary>
    public event Action? Updated;

    public ObservableCollection<BookSectionModel> Sections { get; } = [];
    public bool IsLoaded { get => _isLoaded; private set => Set(ref _isLoaded, value); }

    /// <summary>Whether the search or the filters left no book.</summary>
    public bool IsEmpty { get => _isEmpty; private set => Set(ref _isEmpty, value); }

    public bool ShowsGroups { get => _showsGroups; private set => Set(ref _showsGroups, value); }
    public string Search { get => _search; private set => Set(ref _search, value); }

    /// <summary>Says which name's books are shown when nothing matched what was typed; empty otherwise.</summary>
    public string Correction { get => _correction; private set => Set(ref _correction, value); }

    /// <summary>The other names as close as the one shown.</summary>
    public IReadOnlyList<SearchSuggestionState> Suggestions { get => _suggestions; private set => Set(ref _suggestions, value); }

    /// <summary>The passages the search names.</summary>
    public IReadOnlyList<PassageItem> Passages { get => _passages; private set => Set(ref _passages, value); }

    /// <summary>Says the chapter or verse searched doesn't exist; empty otherwise.</summary>
    public string Notice { get => _notice; private set => Set(ref _notice, value); }

    /// <summary>The testament the person picked last, which the books follow once the shared code answers.</summary>
    public TestamentFilter Testament { get => _testament; private set => Set(ref _testament, value); }

    public BookLayout Layout { get => _layout; private set => Set(ref _layout, value); }
    public NameSortOrder? SortOrder { get => _sortOrder; private set => Set(ref _sortOrder, value); }
    public IReadOnlyList<BookFilter> Filters { get => _filters; private set => Set(ref _filters, value); }

    /// <summary>Forgets a screen of the shared code that is gone, with its search. What it drew stays.</summary>
    public void Reset()
    {
        _state = null;
        _requestedTestament = null;
        _echoedSearch.Reset();
        Search = "";
    }

    public void UpdateTexts(AppTexts texts)
    {
        _texts = texts;
        Draw();
    }

    public void Update(BooksState state)
    {
        _state = state.Loaded;
        if (_state is not null) _echoedSearch.Sync(_state.SearchQuery);
        Draw();
    }

    public Task SearchAsync(string query)
    {
        if (!_echoedSearch.Change(query)) return Task.CompletedTask;
        Search = query;
        return send(BooksEvents.Search(query));
    }

    public Task SelectSuggestionAsync(SearchSuggestionState suggestion) =>
        send(BooksEvents.SelectSuggestion(suggestion.Id));

    public Task SelectTestamentAsync(TestamentFilter testament)
    {
        if (testament == Testament) return Task.CompletedTask;
        _requestedTestament = testament;
        Testament = testament;
        return send(BooksEvents.SelectTestament(testament));
    }

    public Task OpenFiltersAsync() => send(BooksEvents.OpenFilters);

    public Task DismissFiltersAsync() => send(BooksEvents.DismissFilters);

    public Task ToggleFilterAsync(BookFilter filter) => send(BooksEvents.ToggleFilter(filter));

    public Task OpenSortAsync() => send(BooksEvents.OpenSort);

    public Task DismissSortAsync() => send(BooksEvents.DismissSort);

    /// <summary>Picking the order in use again goes back to the Bible's, as the shared code decides.</summary>
    public Task SelectSortOrderAsync(NameSortOrder sortOrder) => send(BooksEvents.SelectSortOrder(sortOrder));

    public Task SelectLayoutAsync(BookLayout layout) =>
        layout == Layout ? Task.CompletedTask : send(BooksEvents.SelectLayout(layout));

    public Task OpenBookAsync(BookModel book) => send(BooksEvents.OpenBook(book.Id));

    public Task OpenPassageAsync(PassageItem passage) => send(BooksEvents.OpenPassage(passage.Title));

    /// <summary>The Enter key opens the first passage the search names.</summary>
    public Task SubmitSearchAsync() => send(BooksEvents.SubmitSearch);

    public Task ToggleFavoriteAsync(BookModel book) => send(BooksEvents.ToggleFavorite(book.Id));

    // Either may come first: the books' state or the app's language.
    private void Draw()
    {
        if (_state is { } state && _texts is { } texts)
        {
            // An answer to an earlier pick must not undo the last one.
            if (_requestedTestament is null || _requestedTestament == state.Testament)
            {
                _requestedTestament = null;
                Testament = state.Testament;
            }
            Search = _echoedSearch.Text;
            ShowsGroups = state.ShowsGroups;
            Layout = state.Layout;
            SortOrder = state.SortOrder;
            if (!Filters.SequenceEqual(state.Filters)) Filters = state.Filters;
            DrawNotices(state, texts);
            DrawSections(state, texts);
        }
        IsLoaded = _state is not null && _texts is not null;
        if (IsLoaded) Updated?.Invoke();
    }

    private void DrawNotices(LoadedBooksState state, AppTexts texts)
    {
        var strings = texts.Strings;
        Correction = state.SearchCorrection is { } correction
            ? strings.Get("search_showing", correction.ShownName, correction.TypedQuery)
            : "";
        var suggestions = state.SearchCorrection?.Suggestions ?? [];
        if (!Suggestions.SequenceEqual(suggestions)) Suggestions = suggestions;
        PassageItem[] passages = [.. state.Passages.Select(passage => PassageItem.Create(passage, texts))];
        if (!Passages.SequenceEqual(passages)) Passages = passages;
        Notice = state.ReferenceNotice switch
        {
            null => "",
            { VerseNumber: { } verse } notice => strings.Get(
                "search_verse_not_found",
                notice.BookName,
                notice.ChapterNumber,
                notice.Count,
                verse),
            { } notice => strings.Get("search_chapter_not_found", notice.BookName, notice.Count, notice.ChapterNumber),
        };
    }

    private void DrawSections(LoadedBooksState state, AppTexts texts)
    {
        BookGroupState[] sections = state.ShowsGroups
            ? [.. state.Groups]
            : state.FilteredBooks.Count > 0 ? [new BookGroupState(ResultsKey, state.FilteredBooks)] : [];
        Sections.Match(
            [.. sections.Select(section => section.Key)],
            section => section.Key,
            key => new BookSectionModel(key));
        for (var i = 0; i < sections.Length; i++)
        {
            var (key, books) = sections[i];
            var title = key == ResultsKey
                ? texts.Strings.GetPlural("books_results_count", books.Count)
                : texts.BookGroupTitle(key);
            Sections[i].Update(title, books, state, texts);
        }
        // The filters may hide the book a reference names while its passage or notice stays.
        IsEmpty = sections.Length == 0 && state.ReferenceNotice is null && state.Passages.Count == 0;
    }
}
