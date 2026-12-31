using System.Text.Json;
using BiblePlanner.Client.App;
using BiblePlanner.Client.Books;
using BiblePlanner.Client.Bridge;
using BiblePlanner.Client.Localization;
using BiblePlanner.Client.Search;
using Xunit;

namespace BiblePlanner.Client.Tests;

public sealed class BooksModelTests
{
    private static readonly BookState Genesis = new("GEN", "Genesis", "25 / 50", 0.5, "50%", false, true, new BookCoverState(0.5, false, false));
    private static readonly BookState Exodus = new("EXO", "Exodus", "0 / 40", 0, "0%", false, false, null);
    private static readonly LoadedBooksState Groups = new(
        TestamentFilter.All,
        SearchQuery: "",
        HighlightQuery: "",
        SearchCorrection: null,
        Passages: [],
        ReferenceNotice: null,
        ShowsGroups: true,
        Groups: [new("pentateuch", [Genesis, Exodus])],
        FilteredBooks: [Genesis, Exodus],
        Filters: [],
        SortOrder: null,
        BookLayout.List,
        AreCoverAnimationsEnabled: true);

    private readonly List<string> _sent = [];
    private readonly BooksModel _model;

    public BooksModelTests()
    {
        _model = new BooksModel(screenEvent =>
        {
            _sent.Add(JsonSerializer.Serialize(screenEvent, BridgeJson.Options));
            return Task.CompletedTask;
        });
        _model.UpdateTexts(Texts());
    }

    [Fact]
    public void Shows_nothing_until_the_books_load()
    {
        _model.Update(new BooksState(null));

        Assert.False(_model.IsLoaded);
        Assert.Empty(_model.Sections);
    }

    [Fact]
    public void Shows_a_cover_only_for_the_books_that_have_one()
    {
        Show(Groups);

        var books = Assert.Single(_model.Sections).Books;
        Assert.Equal([(true, 0.5), (false, 0)], books.Select(book => (book.HasCover, book.CoverShare)));
    }

    [Fact]
    public void Tells_a_finished_book_from_one_whose_finale_was_seen()
    {
        Show(Groups with { Groups = [new("pentateuch", [Genesis with { Cover = new(1, true, false) }, Exodus with { Cover = new(1, true, true) }])] });

        var books = Assert.Single(_model.Sections).Books;
        Assert.Equal([(true, false), (true, true)], books.Select(book => (book.IsCoverChecked, book.IsFinaleVisible)));
    }

    [Theory]
    [InlineData(BookLayout.List, true, true)]
    [InlineData(BookLayout.GridMedium, true, true)]
    [InlineData(BookLayout.GridDense, true, false)]
    [InlineData(BookLayout.List, false, false)]
    public void Moves_the_covers_where_they_are_wanted_and_large_enough(BookLayout layout, bool isEnabled, bool expected)
    {
        Show(Groups with { Layout = layout, AreCoverAnimationsEnabled = isEnabled });

        Assert.Equal(expected, _model.MovesCovers);
    }

    [Fact]
    public void Shows_the_books_under_their_group()
    {
        Show(Groups);

        var section = Assert.Single(_model.Sections);
        Assert.Equal("Pentateuch", section.Title);
        Assert.Equal(["Genesis, 25 / 50, 50%", "Exodus, 0 / 40, 0%"], section.Books.Select(book => book.OpenName));
        Assert.Equal((50, "25 / 50", "Favorite, Genesis"), (section.Books[0].Progress, section.Books[0].Chapters, section.Books[0].FavoriteName));
        Assert.False(_model.IsEmpty);
    }

    [Fact]
    public void Shows_what_a_search_found_in_one_counted_list()
    {
        Show(Groups);

        Show(Groups with { ShowsGroups = false, FilteredBooks = [Genesis], HighlightQuery = "gen" });

        var section = Assert.Single(_model.Sections);
        Assert.Equal("1 book", section.Title);
        Assert.Equal(new NameMatch(0, 3), Assert.Single(section.Books).Match);
    }

    [Fact]
    public void Keeps_a_book_when_its_progress_changes()
    {
        Show(Groups);
        var book = _model.Sections[0].Books[1];

        Show(Groups with { Groups = [new("pentateuch", [Genesis, Exodus with { IsFavorite = true }])] });

        Assert.Same(book, _model.Sections[0].Books[1]);
        Assert.True(book.IsFavorite);
    }

    [Theory]
    [InlineData(null, NameSortOrder.AlphabeticalAscending, """{"type":"selectSortOrder","sortOrder":"AlphabeticalAscending"}""")]
    [InlineData(NameSortOrder.AlphabeticalAscending, NameSortOrder.AlphabeticalDescending, """{"type":"selectSortOrder","sortOrder":"AlphabeticalDescending"}""")]
    [InlineData(NameSortOrder.AlphabeticalAscending, null, """{"type":"selectSortOrder","sortOrder":"AlphabeticalAscending"}""")]
    [InlineData(NameSortOrder.AlphabeticalAscending, NameSortOrder.AlphabeticalAscending, """{"type":"dismissSort"}""")]
    [InlineData(null, null, """{"type":"dismissSort"}""")]
    public async Task Asks_for_the_order_picked(NameSortOrder? inUse, NameSortOrder? picked, string sent)
    {
        Show(Groups with { SortOrder = inUse });

        await _model.SelectSortOrderAsync(picked);

        Assert.Equal([sent], _sent);
    }

    [Fact]
    public async Task Tells_a_second_pick_from_the_first_before_the_order_changes_on_screen()
    {
        Show(Groups);

        await _model.SelectSortOrderAsync(NameSortOrder.AlphabeticalAscending);
        await _model.SelectSortOrderAsync(NameSortOrder.AlphabeticalAscending);
        await _model.SelectSortOrderAsync(null);

        const string Ascending = """{"type":"selectSortOrder","sortOrder":"AlphabeticalAscending"}""";
        Assert.Equal([Ascending, """{"type":"dismissSort"}""", Ascending], _sent);
    }

    [Fact]
    public void Leaves_the_chapters_out_of_the_densest_cards()
    {
        Show(Groups with { Layout = BookLayout.GridDense });

        Assert.Equal("", _model.Sections[0].Books[0].Chapters);
        Assert.Equal("50%", _model.Sections[0].Books[0].Percentage);
    }

    [Fact]
    public void Says_when_nothing_was_found()
    {
        Show(Groups with { ShowsGroups = false, FilteredBooks = [] });

        Assert.True(_model.IsEmpty);
        Assert.Empty(_model.Sections);
    }

    [Fact]
    public void Says_a_chapter_or_a_verse_does_not_exist_instead_of_finding_nothing()
    {
        Show(Groups with { ShowsGroups = false, FilteredBooks = [], ReferenceNotice = new("Genesis", 99, null, 50) });
        Assert.Equal("Genesis goes up to chapter 50. There is no chapter 99.", _model.Notice);
        Assert.False(_model.IsEmpty);

        Show(Groups with { ReferenceNotice = new("Genesis", 1, 99, 31) });

        Assert.Equal("Genesis 1 goes up to verse 31. There is no verse 99.", _model.Notice);
    }

    [Theory]
    [InlineData(PassageTextStatus.WholeChapter, null, "Chapter 1 of 50")]
    [InlineData(PassageTextStatus.Loading, null, "Loading")]
    [InlineData(PassageTextStatus.Unavailable, null, "Download a Bible version to see the verse text here.")]
    [InlineData(PassageTextStatus.Hidden, null, "")]
    [InlineData(PassageTextStatus.Loaded, "A verse", "A verse")]
    public async Task Leads_to_the_passage_a_search_names(PassageTextStatus status, string? text, string detail)
    {
        Show(Groups with
        {
            ShowsGroups = false,
            FilteredBooks = [],
            Passages = [new("Genesis 1:3", 1, 50, true, status, text)],
        });

        var passage = Assert.Single(_model.Passages);
        Assert.Equal(("Genesis 1:3", detail), (passage.Title, passage.Detail));
        Assert.StartsWith("Genesis 1:3, ", passage.OpenName, StringComparison.Ordinal);
        Assert.EndsWith("Chapter read", passage.OpenName, StringComparison.Ordinal);
        Assert.False(_model.IsEmpty);
        await _model.OpenPassageAsync(passage);
        Assert.Equal("""{"type":"openPassage","title":"Genesis 1:3"}""", _sent[^1]);
    }

    [Fact]
    public async Task Puts_a_picked_suggestion_in_the_search()
    {
        var suggestion = new SearchSuggestionState("JOB", "Job");
        Show(Groups);
        await _model.SearchAsync("jop");
        Show(Groups with { SearchQuery = "jop", SearchCorrection = new("Joel", "jop", [suggestion]) });
        Assert.Equal("Showing Joel · you typed “jop”", _model.Correction);

        await _model.SelectSuggestionAsync(Assert.Single(_model.Suggestions));
        Show(Groups with { SearchQuery = "Job" });

        Assert.Equal(("Job", ""), (_model.Search, _model.Correction));
        Assert.Empty(_model.Suggestions);
        Assert.Equal("""{"type":"selectSuggestion","bookId":"JOB"}""", _sent[^1]);
    }

    [Fact]
    public async Task Never_replaces_a_search_with_an_older_answer()
    {
        Show(Groups);
        await _model.SearchAsync("g");
        await _model.SearchAsync("ge");

        Show(Groups with { SearchQuery = "g" });

        Assert.Equal("ge", _model.Search);
        Assert.Equal(2, _sent.Count);
    }

    [Fact]
    public async Task Never_goes_back_to_an_earlier_testament()
    {
        Show(Groups);
        await _model.SelectTestamentAsync(TestamentFilter.OldTestament);
        await _model.SelectTestamentAsync(TestamentFilter.NewTestament);

        Show(Groups with { Testament = TestamentFilter.OldTestament });
        Assert.Equal(TestamentFilter.NewTestament, _model.Testament);
        Show(Groups with { Testament = TestamentFilter.NewTestament });
        Show(Groups);

        Assert.Equal(TestamentFilter.All, _model.Testament);
    }

    [Fact]
    public async Task Sends_nothing_for_what_is_already_picked()
    {
        Show(Groups);

        await _model.SelectTestamentAsync(TestamentFilter.All);
        await _model.SelectLayoutAsync(BookLayout.List);
        await _model.SearchAsync("");

        Assert.Empty(_sent);
    }

    [Fact]
    public async Task Forgets_the_search_of_a_screen_that_is_gone()
    {
        Show(Groups);
        await _model.SearchAsync("gen");

        _model.Reset();
        Show(Groups);

        Assert.Equal("", _model.Search);
    }

    [Theory]
    [InlineData("Gênesis", "genes", 0, 5)]
    [InlineData("1 Samuel", "SAM", 2, 3)]
    [InlineData("Genesis", "job", 0, 0)]
    [InlineData("Genesis", " ", 0, 0)]
    public void Finds_the_part_of_a_name_whatever_its_case_and_accents(string name, string query, int start, int length) =>
        Assert.Equal(new NameMatch(start, length), NameMatch.Find(name, query));

    private void Show(LoadedBooksState state) => _model.Update(new BooksState(state));

    private static AppTexts Texts() => new(
        new AppStrings("en"),
        new Dictionary<string, string>(),
        new Dictionary<string, string> { ["pentateuch"] = "Pentateuch" },
        new Dictionary<string, string>(),
        "support@example.com");
}
