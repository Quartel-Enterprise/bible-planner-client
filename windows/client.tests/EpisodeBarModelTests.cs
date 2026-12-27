using BiblePlanner.Client.Episodes;
using Xunit;

namespace BiblePlanner.Client.Tests;

public sealed class EpisodeBarModelTests
{
    private readonly Recorder _recorder = new();
    private readonly EpisodeBarModel _model = new();

    public EpisodeBarModelTests()
    {
        _model.Connect(_recorder.SendAsync);
        _model.UpdateTexts(Recorder.Texts());
    }

    [Fact]
    public void Shows_nothing_while_no_episode_plays()
    {
        Assert.False(_model.IsShown);
        Show(EpisodePlayerStatus.PLAYING);
        Assert.True(_model.IsShown);
        _model.Update(new EpisodeBarState((EpisodePlayingState?)null));
        Assert.False(_model.IsShown);
    }

    [Theory]
    [InlineData(EpisodePlayerStatus.PLAYING, true, false, "Pause")]
    [InlineData(EpisodePlayerStatus.PAUSED, false, false, "Play")]
    [InlineData(EpisodePlayerStatus.LOADING, false, true, "Play")]
    [InlineData(EpisodePlayerStatus.ENDED, false, false, "Listen again")]
    public void Says_what_the_button_does(EpisodePlayerStatus status, bool isPlaying, bool isLoading, string text)
    {
        Show(status);

        Assert.Equal((isPlaying, isLoading, text), (_model.IsPlaying, _model.IsLoading, _model.PlayText));
        Assert.Equal(("The creation", "Genesis · Ep. 1", 12.5), (_model.Title, _model.Subtitle, _model.Progress));
    }

    [Fact]
    public void Says_the_episode_did_not_load()
    {
        Show(EpisodePlayerStatus.FAILED, percent: null);

        Assert.Equal(("Couldn't load this episode", "Try again", 0), (_model.Subtitle, _model.PlayText, _model.Progress));
    }

    [Fact]
    public async Task Forgets_the_episode_of_a_process_that_is_gone()
    {
        Show(EpisodePlayerStatus.PLAYING);
        await _model.PlayPauseAsync();
        await _model.CloseAsync();
        _model.Connect(_recorder.SendAsync);

        Assert.False(_model.IsShown);
        Assert.Equal(["""{"type":"playPause"}""", """{"type":"close"}"""], _recorder.Sent);
    }

    private void Show(EpisodePlayerStatus status, float? percent = 12.5f) =>
        _model.Update(new EpisodeBarState(new EpisodePlayingState("The creation", "Genesis", 1, status, percent)));
}
