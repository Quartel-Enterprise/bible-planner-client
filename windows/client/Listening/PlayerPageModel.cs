using BiblePlanner.Client.App;
using BiblePlanner.Client.Localization;
using BiblePlanner.Client.Reader;

namespace BiblePlanner.Client.Listening;

/// <summary>The player: draws nothing, only turns the shared state into what the page binds to.</summary>
public sealed class PlayerPageModel(Func<object, Task> send) : Observable
{
    private readonly LeaveOnce _leave = new(send, ListeningEvents.Back, TimeProvider.System);
    private PlayerState? _state;
    private AppTexts? _texts;
    private string _day = "";
    private string _title = "";
    private string _subtitle = "";
    private string _verse = "";
    private string _verseText = "";
    private string _elapsed = "";
    private string _remaining = "";
    private double _progress;
    private bool _isPlaying;
    private bool _canPlay;
    private string _playText = "";
    private string _previous = "";
    private string _next = "";
    private string _problemTitle = "";
    private string _problem = "";
    private string _action = "";
    private string _sleepText = "";
    private string _autoNextText = "";
    private string _highlightText = "";
    private int _speedIndex = -1;
    private int _sleepIndex = -1;
    private bool _isAutoNextOn;
    private bool _isWordHighlightOn;
    private IReadOnlyList<string> _speeds = [];
    private IReadOnlyList<string> _sleepOptions = [];

    /// <summary>Where today's reading is, empty outside of it.</summary>
    public string Day { get => _day; private set => Set(ref _day, value); }

    public string Title { get => _title; private set => Set(ref _title, value); }
    public string Subtitle { get => _subtitle; private set => Set(ref _subtitle, value); }

    /// <summary>Which verse is being read, of how many.</summary>
    public string Verse { get => _verse; private set => Set(ref _verse, value); }

    public string VerseText { get => _verseText; private set => Set(ref _verseText, value); }
    public string Elapsed { get => _elapsed; private set => Set(ref _elapsed, value); }
    public string Remaining { get => _remaining; private set => Set(ref _remaining, value); }

    /// <summary>From 0 to 100.</summary>
    public double Progress { get => _progress; private set => Set(ref _progress, value); }

    public bool IsPlaying { get => _isPlaying; private set => Set(ref _isPlaying, value); }
    public bool CanPlay { get => _canPlay; private set => Set(ref _canPlay, value); }
    public string PlayText { get => _playText; private set => Set(ref _playText, value); }

    /// <summary>The chapter before, empty for none.</summary>
    public string Previous { get => _previous; private set => Set(ref _previous, value); }

    /// <summary>The chapter after, empty for none.</summary>
    public string Next { get => _next; private set => Set(ref _next, value); }

    /// <summary>Why it doesn't play, empty when it can.</summary>
    public string ProblemTitle { get => _problemTitle; private set => Set(ref _problemTitle, value); }

    public string Problem { get => _problem; private set => Set(ref _problem, value); }
    public string Action { get => _action; private set => Set(ref _action, value); }
    public IReadOnlyList<string> Speeds { get => _speeds; private set => Set(ref _speeds, value); }
    public int SpeedIndex { get => _speedIndex; private set => Set(ref _speedIndex, value); }
    public IReadOnlyList<string> SleepOptions { get => _sleepOptions; private set => Set(ref _sleepOptions, value); }
    public int SleepIndex { get => _sleepIndex; private set => Set(ref _sleepIndex, value); }

    /// <summary>When it pauses by itself, empty when it doesn't.</summary>
    public string SleepText { get => _sleepText; private set => Set(ref _sleepText, value); }

    public bool IsAutoNextOn { get => _isAutoNextOn; private set => Set(ref _isAutoNextOn, value); }
    public string AutoNextText { get => _autoNextText; private set => Set(ref _autoNextText, value); }
    public bool IsWordHighlightOn { get => _isWordHighlightOn; private set => Set(ref _isWordHighlightOn, value); }
    public string HighlightText { get => _highlightText; private set => Set(ref _highlightText, value); }

    public void UpdateTexts(AppTexts texts)
    {
        _texts = texts;
        Draw();
    }

    public void Update(PlayerState state)
    {
        _state = state;
        Draw();
    }

    public Task PlayPauseAsync() => send(ListeningEvents.PlayPause);

    public Task PreviousVerseAsync() => send(ListeningEvents.PreviousVerse);

    public Task NextVerseAsync() => send(ListeningEvents.NextVerse);

    public Task PreviousChapterAsync() => send(ListeningEvents.PreviousChapter);

    public Task NextChapterAsync() => send(ListeningEvents.NextChapter);

    /// <param name="progress">From 0 to 100.</param>
    public Task SeekAsync(double progress) => send(ListeningEvents.Seek(progress / 100));

    /// <summary>Whether there is a position to skip from.</summary>
    public bool CanSkip => _state?.CanSkip == true;

    /// <summary>The seconds a key skips, back when negative, or null for a key that doesn't.</summary>
    /// <param name="key">As the shared code names it.</param>
    public int? FindSkip(string key) => _state?.SkipKeys.FirstOrDefault(skip => skip.Key == key)?.Seconds;

    /// <param name="isRepeat">Whether the key is being held.</param>
    public Task SkipByAsync(int seconds, bool isRepeat) => CanSkip
        ? send(ListeningEvents.SkipBy(seconds, isRepeat))
        : Task.CompletedTask;

    public Task SelectSpeedAsync(int index) => index < 0 || index == SpeedIndex || _state is not { } state
        ? Task.CompletedTask
        : send(ListeningEvents.SetSpeed(state.Speeds[index]));

    public Task SelectSleepTimerAsync(int index) => index < 0 || index == SleepIndex
        ? Task.CompletedTask
        : send(ListeningEvents.SetSleepTimer((SleepTimerOption)index));

    public Task SetAutoNextAsync(bool isOn) => isOn == IsAutoNextOn ? Task.CompletedTask : send(ListeningEvents.SetAutoNext(isOn));

    public Task SetWordHighlightAsync(bool isOn) => isOn == IsWordHighlightOn
        ? Task.CompletedTask
        : send(ListeningEvents.SetWordHighlight(isOn));

    public Task ActAsync() => send(ListeningEvents.ActOn(_state?.Session));

    public Task GoBackAsync() => _leave.LeaveAsync();

    private void Draw()
    {
        if (_state is not { } state || _texts is not { } texts) return;
        var strings = texts.Strings;
        Previous = state.Previous is { } previous ? ListeningTexts.NameOf(previous, texts) : "";
        Next = state.Next is { } next ? ListeningTexts.NameOf(next, texts) : "";
        DrawSettings(state, strings);
        // The last one stays while the page leaves.
        if (state.Session is not { } session) return;
        Day = session.Day is { } day
            ? strings.GetPluralOf("listening_player_day_caption", day.ChapterCount, day.Chapter, day.ChapterCount)
            : "";
        Title = ListeningTexts.NameOf(new ChapterLinkState(session.BookId, session.ChapterNumber), texts);
        Subtitle = strings.Get("listening_player_sheet_subtitle", session.Version, session.VerseCount, session.Total);
        Verse = session.VerseNumber is null
            ? ""
            : strings.Get("listening_player_verse_of", session.VerseIndex + 1, session.VerseCount);
        VerseText = session.VerseText ?? "";
        (Elapsed, Remaining, Progress) = (session.Elapsed, $"-{session.Remaining}", session.Progress * 100);
        var problem = ListeningTexts.ProblemOf(session, texts);
        (ProblemTitle, Problem, Action) = (problem?.Title ?? "", problem?.Body ?? "", problem?.Action ?? "");
        CanPlay = problem is null;
        IsPlaying = ListeningTexts.IsPlaying(session);
        PlayText = strings.Get(IsPlaying ? "listening_player_pause" : "listening_player_play");
    }

    private void DrawSettings(PlayerState state, AppStrings strings)
    {
        var speeds = state.Speeds.Select(speed => $"{speed.ToString("0.##", strings.Culture)}×").ToArray();
        // The same ones come again with every word, and setting them would close the list being picked from.
        if (!speeds.SequenceEqual(Speeds)) Speeds = speeds;
        SpeedIndex = state.Speeds.ToList().IndexOf(state.Speed);
        string[] options =
        [
            strings.Get("listening_player_sleep_timer_off"),
            strings.Get("listening_player_sleep_timer_minutes", 15),
            strings.Get("listening_player_sleep_timer_minutes", 30),
            strings.Get("listening_player_sleep_timer_end"),
        ];
        if (!options.SequenceEqual(SleepOptions)) SleepOptions = options;
        SleepIndex = (int)state.SleepTimer.Option;
        SleepText = state.SleepTimer switch
        {
            { Remaining: { } remaining } => strings.Get("listening_player_sleep_timer_pauses_in", remaining),
            { Option: SleepTimerOption.END_OF_CHAPTER } => strings.Get("listening_player_sleep_timer_stops_at_end"),
            _ => "",
        };
        IsAutoNextOn = state.IsAutoNextOn;
        AutoNextText = state.IsAutoNextOn && Next != ""
            ? strings.Get("listening_player_auto_next_on", Next)
            : strings.Get("listening_player_auto_next_off");
        IsWordHighlightOn = state.IsWordHighlightOn;
        HighlightText = strings.Get(state.IsWordHighlightOn
            ? "listening_player_word_highlight_on"
            : "listening_player_word_highlight_off");
    }
}
