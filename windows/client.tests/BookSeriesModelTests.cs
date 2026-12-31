using BiblePlanner.Client.Episodes;
using Xunit;

namespace BiblePlanner.Client.Tests;

public sealed class BookSeriesModelTests
{
    private static readonly LoadedBookSeriesState Genesis = new(
        "GEN",
        ImageUrl: "https://example.com/gen.webp",
        AreCoverAnimationsEnabled: true,
        FinishedCount: 1,
        EpisodeCount: 4,
        Percent: 25,
        IsFinished: false,
        ContinueAction: null,
        IsStarting: false);

    private readonly Recorder _recorder = new();
    private readonly BookSeriesModel _model;

    public BookSeriesModelTests()
    {
        _model = new BookSeriesModel(_recorder.SendAsync);
        _model.UpdateTexts(Recorder.Texts());
    }

    [Fact]
    public void Takes_no_place_without_a_series()
    {
        _model.Update(new BookSeriesState(false, false, null));

        Assert.False(_model.IsShown);
    }

    [Fact]
    public void Holds_its_place_while_the_series_loads()
    {
        _model.Update(new BookSeriesState(true, false, null));

        Assert.Equal((true, false, ""), (_model.IsShown, _model.CanOpen, _model.ContinueText));
        Assert.Equal(Recorder.Texts().Strings.Get("windows_loading"), _model.OpenName);
    }

    [Fact]
    public void Says_the_series_is_on_its_way()
    {
        _model.Update(new BookSeriesState(true, true, null));

        Assert.Equal((true, false, ""), (_model.IsShown, _model.CanOpen, _model.ContinueText));
        Assert.Equal("Coming soon, This book's episodes are on the way.", _model.OpenName);
    }

    [Fact]
    public async Task Opens_the_series_and_goes_on_with_it()
    {
        _model.Update(new BookSeriesState(true, false, new("GEN", null, false, 1, 4, 25, false, new(2, ContinueEpisodeKind.CONTINUE), true)));
        await _model.OpenAsync();
        await _model.ContinueAsync();

        Assert.Equal("Series · 4 episodes, 1 / 4 completed · 25%", _model.OpenName);
        Assert.Equal((true, true, "Continue · Ep. 2", 25), (_model.CanOpen, _model.IsStarting, _model.ContinueText, _model.Progress));
        Assert.Equal(["""{"type":"open"}""", """{"type":"continue"}"""], _recorder.Sent);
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
        var still = Genesis with { AreCoverAnimationsEnabled = false };
        List<string> covers = [];
        _model.PropertyChanged += (_, change) =>
        {
            if (change.PropertyName == nameof(_model.CoverBook)) covers.Add(_model.CoverBook);
        };

        Show(still);
        Show(Genesis);
        Show(still);

        Assert.Equal(["GEN", ""], covers);
        Assert.Equal(still.ImageUrl, _model.ImageUrl);
    }

    [Theory]
    [InlineData(false)]
    [InlineData(true)]
    public void Takes_the_cover_away_with_the_series(bool isComingSoon)
    {
        Show(Genesis);
        _model.Update(new BookSeriesState(true, isComingSoon, null));

        Assert.Equal("", _model.CoverBook);
    }

    private void Show(LoadedBookSeriesState series) => _model.Update(new BookSeriesState(true, false, series));
}
