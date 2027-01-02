using BiblePlanner.Client.Connection;
using BiblePlanner.Client.Episodes;
using Xunit;

namespace BiblePlanner.Client.Tests;

public sealed class SeriesPageModelTests
{
    private static readonly EpisodeState First =
        new(1, "The creation", null, null, null, 8, 0, false, false, EpisodePlayback.NONE, EpisodeDownload.None, 0);
    private static readonly LoadedSeriesState Genesis = new(
        "GEN",
        "Genesis",
        ImageUrl: null,
        AreCoverAnimationsEnabled: false,
        FinishedCount: 1,
        EpisodeCount: 4,
        Percent: 25,
        IsFinished: false,
        CelebratedCount: null,
        ContinueAction: new ContinueActionState(2, ContinueEpisodeKind.CONTINUE),
        Parts: [new SeriesPartState(true, null, [First])],
        Downloads: null);

    private readonly Recorder _recorder = new();
    private readonly SeriesPageModel _model;

    public SeriesPageModelTests()
    {
        _model = new SeriesPageModel(_recorder.SendAsync);
        _model.UpdateTexts(Recorder.Texts());
    }

    [Fact]
    public void Shows_how_much_of_the_series_was_heard()
    {
        Show(Genesis);

        Assert.Equal(("Genesis", "1 / 4 completed · 25%", 25), (_model.Title, _model.ProgressText, _model.Progress));
        Assert.Equal((true, false, "Continue · Ep. 2"), (_model.IsLoaded, _model.IsLoading, _model.ContinueText));
    }

    [Fact]
    public void Says_the_series_is_complete()
    {
        Show(Genesis with { FinishedCount = 4, Percent = 100, IsFinished = true, ContinueAction = null });

        Assert.Equal(("4 / 4 completed · 100% · Series complete", ""), (_model.ProgressText, _model.ContinueText));
    }

    [Theory]
    [InlineData(true, "https://example.com/gen.webp", "GEN")]
    [InlineData(false, "https://example.com/gen.webp", "")]
    [InlineData(true, null, "")]
    public void Animates_the_cover_of_a_series_with_a_picture(bool isEnabled, string? imageUrl, string coverBook)
    {
        Show(Genesis with { ImageUrl = imageUrl, AreCoverAnimationsEnabled = isEnabled });

        Assert.Equal((coverBook, imageUrl), (_model.CoverBook, _model.ImageUrl));
    }

    [Fact]
    public void Starts_and_stops_the_cover_as_the_switch_changes()
    {
        var still = Genesis with { ImageUrl = "https://example.com/gen.webp" };
        List<string> covers = [];
        _model.PropertyChanged += (_, change) =>
        {
            if (change.PropertyName == nameof(_model.CoverBook)) covers.Add(_model.CoverBook);
        };

        Show(still);
        Show(still with { AreCoverAnimationsEnabled = true });
        Show(still);

        Assert.Equal(["GEN", ""], covers);
        Assert.Equal(still.ImageUrl, _model.ImageUrl);
    }

    [Fact]
    public void Names_each_part_of_the_series()
    {
        Show(Genesis with
        {
            Parts =
            [
                new SeriesPartState(true, null, [First]),
                new SeriesPartState(false, "The patriarchs", [First with { Number = 2 }]),
                new SeriesPartState(false, null, [First with { Number = 3 }, First with { Number = 4 }, First with { Number = 5 }]),
                new SeriesPartState(false, null, [First with { Number = 6 }]),
            ],
        });

        Assert.Equal(["Introduction", "The patriarchs", "Episodes 3–5", "Ep. 6"], _model.Parts.Select(part => part.Title));
    }

    [Theory]
    [InlineData(null, null, "8 min")]
    [InlineData(3, 3, "Chapter 3 · 8 min")]
    [InlineData(3, 5, "Chapters 3–5 · 8 min")]
    public void Says_what_an_episode_is_about(int? first, int? last, string details) =>
        Assert.Equal(details, ShowEpisode(First with { FirstChapter = first, LastChapter = last }).Details);

    [Fact]
    public void Says_how_an_episode_stands()
    {
        var episode = ShowEpisode(First with
        {
            Percent = 100,
            IsFinished = true,
            Playback = EpisodePlayback.PAUSED,
            Download = EpisodeDownload.Downloaded,
        });

        Assert.Equal("8 min · Completed · Paused · Downloaded", episode.Details);
        Assert.Equal((true, false, 100), (episode.IsActive, episode.IsPlaying, episode.Progress));
    }

    [Fact]
    public async Task Marks_an_episode_as_the_opposite_of_what_it_is()
    {
        var episode = ShowEpisode(First);
        Assert.Equal("Mark as completed", episode.FinishedName);
        await _model.ToggleFinishedAsync(episode);

        ShowEpisode(First with { IsFinished = true });
        Assert.Equal("Mark as not completed", episode.FinishedName);
        await _model.ToggleFinishedAsync(episode);

        Assert.Equal(
            [
                """{"type":"setFinished","episodeNumber":1,"isFinished":true}""",
                """{"type":"setFinished","episodeNumber":1,"isFinished":false}""",
            ],
            _recorder.Sent);
    }

    [Theory]
    [InlineData(EpisodeDownload.None, "Download episode", """{"type":"download","episodeNumber":1}""")]
    [InlineData(EpisodeDownload.Downloading, "Cancel download, 30%", """{"type":"cancelDownload","episodeNumber":1}""")]
    public async Task Downloads_an_episode_or_stops_it(EpisodeDownload download, string name, string sent)
    {
        var episode = ShowEpisode(First with { Download = download, DownloadPercent = 30 });

        Assert.Equal((name, true), (episode.DownloadName, episode.CanDownload));
        Assert.False(await _model.ToggleDownloadAsync(episode));
        Assert.Equal([sent], _recorder.Sent);
    }

    [Fact]
    public async Task Asks_before_a_download_goes()
    {
        var episode = ShowEpisode(First with { Download = EpisodeDownload.Downloaded });

        Assert.True(await _model.ToggleDownloadAsync(episode));
        Assert.Empty(_recorder.Sent);
        await _model.DeleteDownloadAsync(episode);
        Assert.Equal(["""{"type":"deleteDownload","episodeNumber":1}"""], _recorder.Sent);
    }

    [Fact]
    public async Task Lists_every_download_and_removes_them()
    {
        var exodus = new DownloadedEpisodeState("EXO", "Exodus", 3, "pt-BR", 12_582_912);
        Show(Genesis with { Downloads = new([exodus], 12_582_912) });
        var row = Assert.Single(_model.Downloads);
        await _model.DeleteListedDownloadAsync(row);
        await _model.DeleteAllDownloadsAsync();

        Assert.Equal((true, "12.5 MB in total"), (_model.KeepsDownloads, _model.DownloadsTotal));
        Assert.Equal(("Exodus · Ep. 3", "Portuguese (Brazil) · 12.5 MB", "Remove Exodus, episode 3"), (row.Name, row.Details, row.RemoveName));
        Assert.Equal(
            [
                """{"type":"deleteListedDownload","bookId":"EXO","episodeNumber":3,"language":"pt-BR"}""",
                """{"type":"deleteAllDownloads"}""",
            ],
            _recorder.Sent);
    }

    [Fact]
    public void Keeps_the_list_of_downloads_while_it_stays_the_same()
    {
        EpisodeDownloadsState Downloads() => new([new("EXO", "Exodus", 3, "en", 1)], 1);
        Show(Genesis with { Downloads = Downloads() });
        var rows = _model.Downloads;
        Show(Genesis with { Percent = 50, Downloads = Downloads() });
        Assert.Same(rows, _model.Downloads);

        Show(Genesis);
        Assert.Equal((false, 0), (_model.KeepsDownloads, _model.Downloads.Count));
    }

    [Fact]
    public async Task Celebrates_a_finished_series_until_it_was_told()
    {
        Show(Genesis with { CelebratedCount = 4 });
        Assert.Equal(4, _model.CelebratedCount);
        await _model.FinishCelebrationAsync(4);
        Show(Genesis);

        Assert.Null(_model.CelebratedCount);
        Assert.Equal(["""{"type":"celebrated","episodeCount":4}"""], _recorder.Sent);
    }

    [Theory]
    [InlineData(EpisodesContent.Failed, true)]
    [InlineData(EpisodesContent.Refused, true)]
    [InlineData(EpisodesContent.NotPublished, false)]
    public void Offers_another_try_where_it_may_help(EpisodesContent content, bool canRetry)
    {
        _model.Update(new SeriesState(content, null, null));

        Assert.NotEqual("", _model.Failure);
        Assert.Equal((canRetry, false, false), (_model.CanRetry, _model.IsLoading, _model.IsLoaded));
    }

    [Fact]
    public void Says_why_the_connection_kept_the_series_away()
    {
        _model.Update(new SeriesState(EpisodesContent.Failed, null, ConnectionCause.Server));

        Assert.Equal(("", false, false), (_model.Failure, _model.IsLoading, _model.IsLoaded));
        Assert.Equal("Our server is having trouble", _model.Connection!.Title);
        Assert.StartsWith("The episodes didn't load.", _model.Connection.Message, StringComparison.Ordinal);

        Show(Genesis);

        Assert.Null(_model.Connection);
    }

    [Fact]
    public void Keeps_the_old_text_for_a_series_failure_without_a_cause()
    {
        _model.Update(new SeriesState(EpisodesContent.Failed, null, null));

        Assert.Null(_model.Connection);
        Assert.Equal("Couldn't load the episodes. Try again.", _model.Failure);
    }

    [Fact]
    public async Task Sends_what_the_person_does()
    {
        var episode = ShowEpisode(First);

        await _model.OpenEpisodeAsync(episode);
        await _model.ContinueAsync();
        await _model.RetryAsync();
        await _model.GoBackAsync();

        Assert.Equal(
            ["""{"type":"openEpisode","episodeNumber":1}""", """{"type":"continue"}""", """{"type":"retry"}""", """{"type":"back"}"""],
            _recorder.Sent);
    }

    private EpisodeModel ShowEpisode(EpisodeState episode)
    {
        Show(Genesis with { Parts = [new SeriesPartState(true, null, [episode])] });
        return _model.Parts[0].Episodes[0];
    }

    private void Show(LoadedSeriesState state) => _model.Update(new SeriesState(EpisodesContent.Loaded, state, null));
}
