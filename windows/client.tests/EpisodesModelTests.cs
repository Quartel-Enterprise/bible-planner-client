using BiblePlanner.Client.App;
using BiblePlanner.Client.Books;
using BiblePlanner.Client.Connection;
using BiblePlanner.Client.Episodes;
using BiblePlanner.Client.Localization;
using BiblePlanner.Client.Search;
using Xunit;

namespace BiblePlanner.Client.Tests;

public sealed class EpisodesModelTests
{
    private static readonly SeriesCardState Genesis = new("GEN", "Genesis", "https://example.com/gen.webp", 1, 4, 25, false, false, null);
    private static readonly SeriesCardState Obadiah = new("OBA", "Obadiah", null, 0, 0, 0, false, true, null);
    private static readonly EpisodeState Creation =
        new(1, "The creation", null, 1, 2, 12, 40, false, true, EpisodePlayback.PLAYING, EpisodeDownload.None, 0);
    private static readonly LoadedEpisodesState Series = new(
        SearchQuery: "",
        SearchCorrection: null,
        ReferenceNotice: null,
        ContinueListening: null,
        Episodes: [],
        Groups: [new("pentateuch", [Genesis]), new("minor_prophets", [Obadiah])],
        SortedSeries: [],
        Filters: [],
        SortOrder: null,
        HasFailedSeries: false,
        AreCoverAnimationsEnabled: false);

    private readonly Recorder _recorder = new();
    private readonly EpisodesModel _model;

    public EpisodesModelTests()
    {
        _model = new EpisodesModel(_recorder.SendAsync);
        _model.UpdateTexts(new AppTexts(
            new AppStrings("en"),
            new Dictionary<string, string>(),
            new Dictionary<string, string> { ["pentateuch"] = "Pentateuch", ["minor_prophets"] = "Minor Prophets" },
            new Dictionary<string, string>(),
            "support@example.com"));
    }

    [Fact]
    public void Shows_only_that_it_loads_until_the_series_come()
    {
        _model.Update(new EpisodesState(EpisodesContent.Loading, null, null));

        Assert.Equal((true, false, ""), (_model.IsLoading, _model.IsLoaded, _model.Failure));
    }

    [Theory]
    [InlineData(EpisodesContent.Failed, "Couldn't load the episodes. Try again.")]
    [InlineData(EpisodesContent.Refused, "Couldn't verify this copy of the app, so the episodes can't load. Update the app and try again.")]
    public async Task Says_why_there_is_no_series_and_tries_again(EpisodesContent content, string failure)
    {
        _model.Update(new EpisodesState(content, null, null));
        await _model.RetryAsync();

        Assert.Equal((false, false, failure), (_model.IsLoading, _model.IsLoaded, _model.Failure));
        Assert.Equal(["""{"type":"retry"}"""], _recorder.Sent);
    }

    [Fact]
    public void Says_why_the_connection_kept_the_episodes_away()
    {
        _model.Update(new EpisodesState(EpisodesContent.Failed, null, ConnectionCause.Offline));

        Assert.Equal(("", false, false), (_model.Failure, _model.IsLoading, _model.IsLoaded));
        Assert.Equal(("You're offline", "The episodes didn't load. Connect to go on."), (_model.Connection!.Title, _model.Connection.Message));
        Assert.Equal((false, true), (_model.Connection.IsCostly, _model.Connection.RetriesByItself));

        Show(Series);

        Assert.Null(_model.Connection);
    }

    [Fact]
    public void Keeps_the_old_text_for_a_failure_without_a_cause()
    {
        _model.Update(new EpisodesState(EpisodesContent.Failed, null, null));

        Assert.Null(_model.Connection);
        Assert.NotEqual("", _model.Failure);
    }

    [Fact]
    public void Shows_the_series_under_their_group()
    {
        Show(Series);

        Assert.Equal(["Pentateuch", "Minor Prophets"], _model.Sections.Select(section => section.Title));
        var genesis = Assert.Single(_model.Sections[0].Series);
        Assert.Equal(("Genesis, 1 / 4 completed · 25%", 25, false), (genesis.OpenName, genesis.Progress, genesis.IsComingSoon));
        Assert.Equal((false, false), (_model.IsEmpty, _model.CanContinue));
    }

    [Fact]
    public async Task Opens_a_series_but_not_one_still_to_come()
    {
        Show(Series);

        await _model.OpenSeriesAsync(_model.Sections[0].Series[0]);
        await _model.OpenSeriesAsync(_model.Sections[1].Series[0]);

        Assert.Equal("Coming soon", _model.Sections[1].Series[0].Details);
        Assert.Equal(["""{"type":"openSeries","bookId":"GEN"}"""], _recorder.Sent);
    }

    [Fact]
    public void Shows_the_series_by_name_without_groups()
    {
        Show(Series with { Groups = [], SortedSeries = [Obadiah, Genesis], SortOrder = NameSortOrder.AlphabeticalDescending });

        var section = Assert.Single(_model.Sections);
        Assert.Equal("", section.Title);
        Assert.Equal(["Obadiah", "Genesis"], section.Series.Select(series => series.Name));
        Assert.Equal(NameSortOrder.AlphabeticalDescending, _model.SortOrder);
    }

    [Theory]
    [InlineData(true, "https://example.com/gen.webp", false, "GEN")]
    [InlineData(false, "https://example.com/gen.webp", false, "")]
    [InlineData(true, null, false, "")]
    [InlineData(true, "https://example.com/gen.webp", true, "")]
    public void Animates_the_cover_of_a_series_out_with_a_picture(bool isEnabled, string? imageUrl, bool isComingSoon, string coverBook)
    {
        var series = Genesis with { ImageUrl = imageUrl, IsComingSoon = isComingSoon };
        Show(Series with { Groups = [new("pentateuch", [series])], AreCoverAnimationsEnabled = isEnabled });

        var card = Assert.Single(_model.Sections[0].Series);
        Assert.Equal((coverBook, imageUrl), (card.CoverBook, card.ImageUrl));
    }

    [Theory]
    [InlineData(false)]
    [InlineData(true)]
    public void Starts_and_stops_the_covers_on_the_cards_already_there(bool isSorted)
    {
        var still = isSorted
            ? Series with { Groups = [], SortedSeries = [Genesis, Obadiah], SortOrder = NameSortOrder.AlphabeticalAscending }
            : Series;
        Show(still);
        var card = _model.Sections[0].Series[0];
        List<string> covers = [];
        card.PropertyChanged += (_, change) =>
        {
            if (change.PropertyName == nameof(card.CoverBook)) covers.Add(card.CoverBook);
        };

        Show(still with { AreCoverAnimationsEnabled = true });
        Show(still);

        Assert.Equal(["GEN", ""], covers);
        Assert.Same(card, _model.Sections[0].Series[0]);
        Assert.Equal(Genesis.ImageUrl, card.ImageUrl);
    }

    [Fact]
    public async Task Goes_back_to_the_order_of_the_Bible_by_picking_the_one_in_use_again()
    {
        Show(Series with { SortOrder = NameSortOrder.AlphabeticalDescending });

        await _model.SelectSortOrderAsync(null);

        Assert.Equal(["""{"type":"selectSortOrder","sortOrder":"AlphabeticalDescending"}"""], _recorder.Sent);
    }

    [Fact]
    public async Task Only_closes_the_menu_when_the_order_picked_is_the_one_in_use()
    {
        Show(Series with { SortOrder = NameSortOrder.AlphabeticalDescending });

        await _model.SelectSortOrderAsync(NameSortOrder.AlphabeticalDescending);

        Assert.Equal(["""{"type":"dismissSort"}"""], _recorder.Sent);
    }

    [Theory]
    [InlineData(EpisodeSuggestionReason.CONTINUE, "Continue listening")]
    [InlineData(EpisodeSuggestionReason.START, "Start here")]
    [InlineData(EpisodeSuggestionReason.READING_PLAN, "For your reading of Genesis")]
    [InlineData(EpisodeSuggestionReason.UP_NEXT, "Up next")]
    [InlineData(EpisodeSuggestionReason.LISTEN_AGAIN, "Listen again")]
    public void Titles_the_episode_by_why_it_is_offered(EpisodeSuggestionReason reason, string title)
    {
        Show(Series with { ContinueListening = new("Genesis", 0, "Before We Begin", null, 0, ContinueEpisodeKind.START, false, 4, reason, true, true, null) });

        Assert.Equal((title, "", "Start · Free · 4 min"), (_model.ContinueReason, _model.About, _model.ContinueText));
        Assert.Equal(_model.ContinueText, _model.ContinueName);
        Assert.Equal("Genesis · Introduction", _model.ContinuePlace);
        Assert.False(_model.HasProContinuation);
    }

    [Fact]
    public async Task Introduces_the_tab_and_offers_where_the_last_series_goes_on_with_Pro()
    {
        Show(Series with
        {
            ContinueListening = new(
                "Exodus", 0, "Before We Begin", null, 0, ContinueEpisodeKind.START, false, 5,
                EpisodeSuggestionReason.START, false, true, new("Genesis", 1, "In the Beginning")),
        });
        await _model.ContinueWithProAsync();

        Assert.EndsWith("The introductions are free.", _model.About);
        Assert.Equal(
            (true, "Continue Genesis", "Ep. 1 · In the Beginning · Pro"),
            (_model.HasProContinuation, _model.ProContinuationTitle, _model.ProContinuationEpisode));
        Assert.Equal("Continue Genesis, Ep. 1 · In the Beginning · Pro", _model.ProContinuationName);
        Assert.Equal(["""{"type":"continueWithPro"}"""], _recorder.Sent);
    }

    [Theory]
    [InlineData(ContinueEpisodeKind.CONTINUE, "Continue · Ep. 2")]
    [InlineData(ContinueEpisodeKind.START, "Start · Ep. 2")]
    [InlineData(ContinueEpisodeKind.LISTEN_AGAIN, "Listen again")]
    public async Task Offers_the_episode_to_go_on_with(ContinueEpisodeKind kind, string text)
    {
        Show(Series with { ContinueListening = new("Genesis", 2, "The fall", null, 40, kind, true, 12, EpisodeSuggestionReason.CONTINUE, true, false, null) });
        await _model.ContinueAsync();

        Assert.True(_model.CanContinue);
        Assert.Equal(("The fall", "Genesis · Ep. 2", text), (_model.ContinueTitle, _model.ContinuePlace, _model.ContinueText));
        Assert.Equal((40, true), (_model.ContinueProgress, _model.IsContinueLocked));
        Assert.Equal($"{text}, Pro", _model.ContinueName);
        Assert.Equal(["""{"type":"continue"}"""], _recorder.Sent);
    }

    [Fact]
    public async Task Shows_the_episodes_a_searched_passage_is_in()
    {
        Show(Series with { Groups = [], Episodes = [new("GEN", "Genesis", Creation)] });
        var episode = Assert.Single(_model.Episodes);
        await _model.OpenEpisodeAsync(episode);

        Assert.Equal((true, false), (_model.HasEpisodes, _model.IsEmpty));
        Assert.Equal("Genesis · Ep. 1, The creation, Chapters 1–2 · 12 min · Pro episode · Playing", episode.OpenName);
        Assert.Equal(["""{"type":"openEpisode","bookId":"GEN","episodeNumber":1}"""], _recorder.Sent);
    }

    [Fact]
    public async Task Says_what_the_search_was_read_as()
    {
        var job = new SearchSuggestionState("JOB", "Job");
        Show(Series with { SearchQuery = "genese", SearchCorrection = new("Genesis", "genese", [job]) });
        await _model.SelectSuggestionAsync(job);

        Assert.Contains("Genesis", _model.Correction);
        Assert.Equal([job], _model.Suggestions);
        Assert.Equal(["""{"type":"selectSuggestion","bookId":"JOB"}"""], _recorder.Sent);
    }

    [Fact]
    public void Says_the_searched_chapter_does_not_exist_instead_of_finding_nothing()
    {
        Show(Series with { Groups = [], ReferenceNotice = new("Genesis", 99, null, 50) });

        Assert.Contains("50", _model.Notice);
        Assert.False(_model.IsEmpty);
    }

    [Fact]
    public void Says_nothing_was_found()
    {
        Show(Series with { Groups = [], Filters = [EpisodeFilter.Downloaded] });

        Assert.True(_model.IsEmpty);
        Assert.Equal([EpisodeFilter.Downloaded], _model.Filters);
    }

    [Fact]
    public async Task Keeps_what_is_typed_over_an_older_answer()
    {
        Show(Series);
        await _model.SearchAsync("ge");
        await _model.SearchAsync("gen");
        Show(Series with { SearchQuery = "ge" });

        Assert.Equal("gen", _model.Search);
        Assert.Equal(["""{"type":"search","query":"ge"}""", """{"type":"search","query":"gen"}"""], _recorder.Sent);
    }

    [Fact]
    public async Task Forgets_the_search_of_a_process_that_is_gone()
    {
        await _model.SearchAsync("gen");
        _model.Reset();

        Assert.Equal("", _model.Search);
    }

    [Fact]
    public void Tells_that_some_series_did_not_load()
    {
        Show(Series with { HasFailedSeries = true });

        Assert.True(_model.HasFailedSeries);
        Assert.Equal("", _model.Failure);
    }

    [Theory]
    [InlineData(EpisodeNotice.PlaybackFailed, false, "Couldn't play this episode.")]
    [InlineData(EpisodeNotice.DownloadFailed, false, "Couldn't download the episode. Try again.")]
    [InlineData(EpisodeNotice.DownloadFailed, true, "There isn't enough space to download the episode.")]
    public void Says_what_went_wrong_with_an_episode(string type, bool isStorageFull, string expected) =>
        Assert.Equal(AppNotice.Error(expected), new EpisodeNotice(type, isStorageFull).ToNotice(new AppStrings("en")));

    private void Show(LoadedEpisodesState state) => _model.Update(new EpisodesState(EpisodesContent.Loaded, state, null));
}
