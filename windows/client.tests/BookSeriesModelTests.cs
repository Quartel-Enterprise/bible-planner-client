using BiblePlanner.Client.Episodes;
using Xunit;

namespace BiblePlanner.Client.Tests;

public sealed class BookSeriesModelTests
{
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
}
