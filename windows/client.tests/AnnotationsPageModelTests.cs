using BiblePlanner.Client.Annotations;
using BiblePlanner.Client.Verses;
using Xunit;

namespace BiblePlanner.Client.Tests;

public sealed class AnnotationsPageModelTests
{
    private static readonly HighlightColorState Teal = new("teal", null, null, null);
    private static readonly HighlightColorState Custom = new("c:200:60", 200, 80, 60);
    private static readonly DateOnly Today = new(2026, 12, 26);

    private static readonly AnnotationItemState Verse = new(
        "verse", "GEN", 1, "3-4", "NVI", "Light. ", Teal, IsSaved: true, Note: null, IsHandwritten: false, Phrases: []);

    private static readonly AnnotationsContentState Content = new(
        TotalCount: 4,
        ShownCount: 1,
        [new(AnnotationTypeFilter.ALL, true), new(AnnotationTypeFilter.NOTES, false)],
        [new(Teal, 2, false), new(Custom, 0, false), new(new HighlightColorState("silver", null, null, null), 1, false)],
        [new(null, 4, true), new("GEN", 3, false)],
        [new(AnnotationPeriod.ANY, 4, true), new(AnnotationPeriod.LAST_7_DAYS, 2, false), new(AnnotationPeriod.CUSTOM, 0, false)],
        RangeStart: null,
        RangeEnd: null,
        Today,
        HasActiveFilters: false,
        [new(AnnotationGroupKind.Today, null, null, [Verse])],
        OtherVersions: []);

    private readonly Recorder _shared = new();
    private readonly AnnotationsPageModel _model;

    public AnnotationsPageModelTests()
    {
        _model = new AnnotationsPageModel(_shared.SendAsync);
        _model.UpdateTexts(Recorder.Texts());
    }

    [Fact]
    public void Waits_for_the_annotations()
    {
        Update(null);
        Assert.Equal((true, false, false), (_model.IsLoading, _model.IsEmpty, _model.HasAnnotations));

        Update(Content);
        Assert.Equal((false, false, true, "1 item"), (_model.IsLoading, _model.IsEmpty, _model.HasAnnotations, _model.Count));
    }

    [Fact]
    public void Shows_a_marked_verse()
    {
        Update(Content);

        var item = Assert.Single(Assert.Single(_model.Groups).Items);
        Assert.Equal(("Genesis 1:3-4", "NVI", "Light.", true, false), (item.Title, item.Version, item.Text, item.IsSaved, item.HasNote));
        Assert.Equal(HighlightColor.From(Teal), item.Color);
        Assert.Equal(("Genesis 1:3-4, NVI, Light.", "More options, Genesis 1:3-4"), (item.OpenName, item.MoreName));
    }

    [Fact]
    public void Shows_the_phrases_in_place_of_the_text_and_takes_the_color_of_the_first()
    {
        Update(With(Verse with { Color = null, Phrases = [new("Let there be", Custom), new("light", Teal)] }));

        var item = _model.Groups[0].Items[0];
        Assert.Equal("", item.Text);
        Assert.Equal(["Let there be", "light"], item.Phrases.Select(phrase => phrase.Quote));
        Assert.Equal(HighlightColor.From(Custom), item.Color);
    }

    [Theory]
    [InlineData(null, false, false, "", "")]
    [InlineData("A note", false, true, "“A note”", "")]
    [InlineData("", true, true, "", "Handwritten note")]
    public void Shows_the_note(string? note, bool isHandwritten, bool hasNote, string text, string handwritten)
    {
        Update(With(Verse with { Note = note, IsHandwritten = isHandwritten }));

        var item = _model.Groups[0].Items[0];
        Assert.Equal((hasNote, text, handwritten), (item.HasNote, item.Note, item.Handwritten));
    }

    [Theory]
    [InlineData("en", AnnotationGroupKind.Today, null, null, "Today")]
    [InlineData("pt-BR", AnnotationGroupKind.Yesterday, null, null, "Ontem")]
    [InlineData("en", AnnotationGroupKind.Month, 9, null, "September")]
    [InlineData("en", AnnotationGroupKind.Month, 12, 2025, "December 2025")]
    [InlineData("pt-BR", AnnotationGroupKind.Month, 12, 2025, "Dezembro de 2025")]
    [InlineData("es", AnnotationGroupKind.Month, 3, null, "Marzo")]
    public void Names_when_the_verses_were_marked(string locale, AnnotationGroupKind kind, int? month, int? year, string title)
    {
        _model.UpdateTexts(Recorder.Texts(locale));

        Update(Content with { Groups = [new(kind, month, year, [Verse])] });

        Assert.Equal(title, Assert.Single(_model.Groups).Title);
    }

    [Fact]
    public void Keeps_the_rows_that_stay()
    {
        Update(Content with { Groups = [new(AnnotationGroupKind.Today, null, null, [Verse with { Key = "other" }, Verse])] });
        var row = _model.Groups[0].Items[1];

        Update(Content);

        Assert.Same(row, Assert.Single(_model.Groups[0].Items));
    }

    [Fact]
    public void Offers_the_filters_with_their_counts()
    {
        Update(Content);

        Assert.Equal([new(AnnotationTypeFilter.ALL, "All", true), new(AnnotationTypeFilter.NOTES, "Notes", false)], _model.Types);
        Assert.Equal([new(null, "All books (4)", true), new("GEN", "Genesis (3)", false)], _model.Books);
        // Nothing to count in a range not picked yet.
        Assert.Equal(["Any date (4)", "Last 7 days (2)", "Custom"], _model.Periods.Select(item => item.Text));
        Assert.Equal(("Book", false, "Date", false), (_model.Book, _model.IsBookSelected, _model.Period, _model.IsPeriodSelected));
    }

    [Fact]
    public void Dims_the_colors_with_nothing_and_leaves_out_one_it_does_not_know()
    {
        Update(Content);
        Assert.Equal(
            [("teal", "Filter by Teal", false), ("c:200:60", "Filter by custom color", true)],
            _model.Colors.Select(item => (item.Key, item.Name, item.IsDimmed)));

        Update(Content with { Colors = [new(Teal, 2, false), new(Custom, 1, true)] });
        Assert.Equal([true, false], _model.Colors.Select(item => item.IsDimmed));
    }

    [Fact]
    public void Names_the_filters_picked()
    {
        Update(Content with
        {
            Books = [new(null, 4, false), new("GEN", 3, true)],
            Periods = [new(AnnotationPeriod.LAST_7_DAYS, 2, true)],
        });

        Assert.Equal(("Genesis", true, "Last 7 days", true), (_model.Book, _model.IsBookSelected, _model.Period, _model.IsPeriodSelected));
    }

    [Theory]
    [InlineData("en", "2026-12-01", "2026-12-05", "Dec 1 – Dec 5")]
    [InlineData("en", "2026-12-01", "2026-12-01", "Dec 1")]
    [InlineData("en", "2025-12-01", "2026-01-05", "Dec 1, 2025 – Jan 5")]
    [InlineData("es", "2026-12-01", "2026-12-01", "1 dic")]
    [InlineData("pt-BR", "2025-12-05", "2026-01-05", "5 de dez. de 2025 – 5 de jan.")]
    public void Names_the_range_applied(string locale, string start, string end, string text)
    {
        _model.UpdateTexts(Recorder.Texts(locale));

        Update(Content with
        {
            Periods = [new(AnnotationPeriod.CUSTOM, 2, true)],
            RangeStart = DateOnly.Parse(start),
            RangeEnd = DateOnly.Parse(end),
        });

        Assert.Equal((text, $"{text} (2)"), (_model.Period, _model.Periods[0].Text));
    }

    [Theory]
    [InlineData("", "No items match these filters", "Try widening the period or changing the type.")]
    [InlineData(" light ", "No results for “light”", "We search the reference, the verse text and the notes.")]
    public void Says_why_nothing_is_shown(string query, string title, string hint)
    {
        Update(Content with { ShownCount = 0, Groups = [], OtherVersions = [new("NAA", "NAA", 2)] }, query);

        Assert.Equal((title, hint, ""), (_model.NoResultsTitle, _model.NoResultsHint, _model.Count));
        Assert.Empty(_model.OtherVersions);
    }

    [Fact]
    public void Tells_nothing_marked_from_marks_in_another_version()
    {
        var empty = Content with { TotalCount = 0, ShownCount = 0, Groups = [] };
        Update(empty);
        Assert.Equal((true, "Nothing marked yet", ""), (_model.IsEmpty, _model.EmptyTitle, _model.NoResultsTitle));

        Update(empty with { OtherVersions = [new("NAA", "NAA", 2)] });
        Assert.Equal((true, "Nothing marked in this version"), (_model.IsEmpty, _model.EmptyTitle));
        Assert.Equal([new("NAA", "2 marks in NAA", "Use NAA")], _model.OtherVersions);
    }

    [Fact]
    public void Asks_before_removing_and_closes_with_the_state()
    {
        _model.Update(new AnnotationsState("", false, new PendingRemovalState("EXO", 2, "5"), Content));
        Assert.Equal("Remove Exodus 2:5?", _model.RemovalTitle);

        Update(Content);
        Assert.Equal("", _model.RemovalTitle);
    }

    [Fact]
    public void Opens_the_range_picker_from_the_range_applied()
    {
        var start = new DateOnly(2026, 12, 1);
        _model.Update(new AnnotationsState("", true, null, Content with { RangeStart = start, RangeEnd = start }));
        Assert.Equal(new RangePickerState(start, start, Today), _model.RangePicker);

        Update(Content);
        Assert.Null(_model.RangePicker);
    }

    [Fact]
    public async Task Keeps_what_is_typed_over_an_older_answer_until_the_filters_are_cleared()
    {
        Update(Content);
        await _model.SearchAsync("l");
        await _model.SearchAsync("li");
        Update(Content, "l");
        Assert.Equal("li", _model.Search);

        Update(Content, "li");
        Update(Content);

        Assert.Equal("", _model.Search);
        Assert.Equal(["""{"type":"search","query":"l"}""", """{"type":"search","query":"li"}"""], _shared.Sent);
    }

    [Fact]
    public async Task Leaves_once()
    {
        await _model.GoBackAsync();
        await _model.GoBackAsync();

        Assert.Equal(["""{"type":"back"}"""], _shared.Sent);
    }

    private static AnnotationsContentState With(AnnotationItemState item) =>
        Content with { Groups = [new(AnnotationGroupKind.Today, null, null, [item])] };

    private void Update(AnnotationsContentState? content, string query = "") =>
        _model.Update(new AnnotationsState(query, false, null, content));
}
