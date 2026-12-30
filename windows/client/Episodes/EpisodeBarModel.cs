using BiblePlanner.Client.App;

namespace BiblePlanner.Client.Episodes;

/// <summary>The bar under every page while an episode plays: turns the shared state into what it binds to.</summary>
public sealed class EpisodeBarModel : Observable, IHideable
{
    private Func<object, Task> _send = _ => Task.CompletedTask;
    private EpisodeBarState _state = new((EpisodePlayingState?)null);
    private AppTexts? _texts;
    private bool _isShown;
    private bool _isPlaying;
    private bool _isLoading;
    private string _title = "";
    private string _subtitle = "";
    private string _playText = "";
    private double _progress;

    public bool IsShown { get => _isShown; private set => Set(ref _isShown, value); }
    public bool IsPlaying { get => _isPlaying; private set => Set(ref _isPlaying, value); }
    public bool IsLoading { get => _isLoading; private set => Set(ref _isLoading, value); }
    public string Title { get => _title; private set => Set(ref _title, value); }

    /// <summary>The series and the episode's number, or why it doesn't play.</summary>
    public string Subtitle { get => _subtitle; private set => Set(ref _subtitle, value); }

    /// <summary>What the button does now, to say aloud.</summary>
    public string PlayText { get => _playText; private set => Set(ref _playText, value); }

    /// <summary>From 0 to 100.</summary>
    public double Progress { get => _progress; private set => Set(ref _progress, value); }

    /// <summary>Starts over on another process, which hasn't told anything yet.</summary>
    public void Connect(Func<object, Task> send)
    {
        _send = send;
        Update(new EpisodeBarState((EpisodePlayingState?)null));
    }

    public void UpdateTexts(AppTexts texts)
    {
        _texts = texts;
        Draw();
    }

    public void Update(EpisodeBarState state)
    {
        _state = state;
        Draw();
    }

    public Task OpenAsync() => _send(EpisodeBarEvents.Open);

    public Task PlayPauseAsync() => _send(EpisodeBarEvents.PlayPause);

    public Task CloseAsync() => _send(EpisodeBarEvents.Close);

    private void Draw()
    {
        IsShown = _state.Playing is not null && _texts is not null;
        if (_state.Playing is not { } episode || _texts is not { } texts) return;
        var strings = texts.Strings;
        Title = episode.Title;
        Subtitle = episode.Status == EpisodePlayerStatus.FAILED
            ? strings.Get("episode_player_failed_title")
            : EpisodeTexts.PlaceOf(episode.SeriesTitle, episode.EpisodeNumber, strings);
        IsPlaying = episode.Status == EpisodePlayerStatus.PLAYING;
        IsLoading = episode.Status == EpisodePlayerStatus.LOADING;
        PlayText = strings.Get(episode.Status switch
        {
            EpisodePlayerStatus.PLAYING => "episode_player_pause",
            EpisodePlayerStatus.ENDED => "episode_mini_player_replay",
            EpisodePlayerStatus.FAILED => "episode_player_retry",
            _ => "episode_player_play",
        });
        Progress = episode.Percent ?? 0;
    }
}
