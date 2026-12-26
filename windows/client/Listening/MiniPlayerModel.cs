using BiblePlanner.Client.App;

namespace BiblePlanner.Client.Listening;

/// <summary>The bar under every page while a chapter plays: draws nothing, only turns the shared state into what it binds to.</summary>
public sealed class MiniPlayerModel : Observable
{
    private Func<object, Task> _send = _ => Task.CompletedTask;
    private MiniPlayerState _state = new((ListeningSessionState?)null);
    private AppTexts? _texts;
    private bool _isShown;
    private bool _isCovered;
    private bool _isPlaying;
    private bool _canPlay;
    private string _title = "";
    private string _subtitle = "";
    private string _playText = "";
    private string _action = "";
    private double _progress;

    /// <summary>Not over the player itself, which has all of it.</summary>
    public bool IsShown { get => _isShown; private set => Set(ref _isShown, value); }

    public bool IsPlaying { get => _isPlaying; private set => Set(ref _isPlaying, value); }

    /// <summary>Whether there is a chapter to play, and not something to solve first.</summary>
    public bool CanPlay { get => _canPlay; private set => Set(ref _canPlay, value); }

    public string Title { get => _title; private set => Set(ref _title, value); }
    public string Subtitle { get => _subtitle; private set => Set(ref _subtitle, value); }

    /// <summary>What the button does now, to say aloud.</summary>
    public string PlayText { get => _playText; private set => Set(ref _playText, value); }

    /// <summary>What solves what stopped it, empty for nothing.</summary>
    public string Action { get => _action; private set => Set(ref _action, value); }

    /// <summary>From 0 to 100.</summary>
    public double Progress { get => _progress; private set => Set(ref _progress, value); }

    /// <summary>Starts over on another process, which hasn't told anything yet.</summary>
    public void Connect(Func<object, Task> send)
    {
        _send = send;
        Update(new MiniPlayerState((ListeningSessionState?)null));
    }

    public void UpdateTexts(AppTexts texts)
    {
        _texts = texts;
        Draw();
    }

    public void Update(MiniPlayerState state)
    {
        _state = state;
        Draw();
    }

    /// <summary>Whether the player is the page in view.</summary>
    public void Cover(bool isCovered)
    {
        _isCovered = isCovered;
        Draw();
    }

    public Task OpenAsync() => _send(ListeningEvents.Open);

    public Task PlayPauseAsync() => _send(ListeningEvents.PlayPause);

    public Task NextVerseAsync() => _send(ListeningEvents.NextVerse);

    public Task ActAsync() => _send(
        _state.Session?.Status == ListeningStatus.NEXT_LOCKED ? ListeningEvents.Unlock : ListeningEvents.Solve);

    public Task CloseAsync() => _send(ListeningEvents.Close);

    private void Draw()
    {
        IsShown = _state.Session is not null && _texts is not null && !_isCovered;
        if (_state.Session is not { } session || _texts is not { } texts) return;
        var problem = ListeningTexts.ProblemOf(session, texts);
        Title = problem?.Title ?? ListeningTexts.PlaceOf(session, texts);
        Subtitle = problem?.Body ?? ListeningTexts.ProgressOf(session, texts.Strings);
        Action = problem?.Action ?? "";
        CanPlay = problem is null;
        IsPlaying = ListeningTexts.IsPlaying(session);
        PlayText = texts.Strings.Get(IsPlaying ? "read_listening_pause"
            : session.Status == ListeningStatus.INTERRUPTED ? "read_listening_resume"
            : "read_listening_play");
        Progress = session.Progress * 100;
    }
}
