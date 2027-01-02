using System.Collections.ObjectModel;
using System.Globalization;
using BiblePlanner.Client.App;
using BiblePlanner.Client.Listening;
using BiblePlanner.Client.Localization;

namespace BiblePlanner.Client.Episodes;

/// <summary>An episode's player: draws nothing, only turns the shared state and its frames into what the page binds to.</summary>
public sealed class EpisodePlayerModel(Func<object, Task> send) : Observable
{
    private readonly LeaveOnce _leave = new(send, EpisodePlayerEvents.Back, TimeProvider.System);
    private EpisodePlayerState? _state;
    private PlayerFrameState? _frame;
    private AppTexts? _texts;
    private IReadOnlyList<TranscriptLineState> _drawnTranscript = [];
    private IReadOnlyList<EpisodePartState> _drawnParts = [];
    private PlayerCover? _cover;
    private PlayerSettingsState? _settings;
    private IReadOnlyList<PlayerLineModel> _transcript = [];
    private IReadOnlyList<PlayerLineModel> _parts = [];
    private PlayerLineModel? _currentLine;
    private string _title = "";
    private string _details = "";
    private string _playText = "";
    private string _time = "";
    private string _downloadName = "";
    private string _finishedName = "";
    private string _subtitle = "";
    private string _subtitleSpeaker = "";
    private string _speaker = "";
    private string _speakerName = "";
    private string _sleepTimer = "";
    private double _duration = 1;
    private double _position;
    private double _downloadProgress;
    private bool _isLoaded;
    private bool _isPlaying;
    private bool _isBuffering;
    private bool _canPlay;
    private bool _hasPrevious;
    private bool _hasNext;
    private bool _isTranscriptOpen;
    private bool? _requestedTranscript;
    private bool _isAudioOnly;
    private bool _isTheaterOn;
    private bool _canBeTheater;
    private bool _hasTheaterRoom;
    private bool _isFinished;
    private bool _isLiked;
    private bool _isDisliked;
    private bool _canDownload;
    private bool _isDownloading;
    private bool _isDownloaded;
    private bool _isShortcutListOpen;
    private int? _celebratedCount;

    /// <summary>The picture moved, with what is over it.</summary>
    public event Action<PlayerFrameState>? FrameChanged;

    public ObservableCollection<EpisodeModel> Episodes { get; } = [];
    public bool IsLoaded { get => _isLoaded; private set => Set(ref _isLoaded, value); }

    /// <summary>What is over the picture, or null.</summary>
    public PlayerCover? Cover { get => _cover; private set => Set(ref _cover, value); }

    public string Title { get => _title; private set => Set(ref _title, value); }

    /// <summary>The chapters it is about, its place in the series and how long it is.</summary>
    public string Details { get => _details; private set => Set(ref _details, value); }

    public bool IsPlaying { get => _isPlaying; private set => Set(ref _isPlaying, value); }

    /// <summary>While the sound is on its way, with the picture there already.</summary>
    public bool IsBuffering { get => _isBuffering; private set => Set(ref _isBuffering, value); }

    /// <summary>Whether there is a place to go to in the episode.</summary>
    public bool CanPlay { get => _canPlay; private set => Set(ref _canPlay, value); }

    public string PlayText { get => _playText; private set => Set(ref _playText, value); }

    /// <summary>In seconds, never 0, which a slider can't end at.</summary>
    public double Duration { get => _duration; private set => Set(ref _duration, value); }

    /// <summary>In seconds.</summary>
    public double Position { get => _position; private set => Set(ref _position, value); }

    public string Time { get => _time; private set => Set(ref _time, value); }

    /// <summary>Where it is, as a link that starts there says it.</summary>
    public string PositionText => TimeOf(Position);

    public bool IsAudioOnly { get => _isAudioOnly; private set => Set(ref _isAudioOnly, value); }
    public bool HasPrevious { get => _hasPrevious; private set => Set(ref _hasPrevious, value); }
    public bool HasNext { get => _hasNext; private set => Set(ref _hasNext, value); }
    public string Subtitle { get => _subtitle; private set => Set(ref _subtitle, value); }

    /// <summary>Who says the subtitle; empty unless the person asked for it.</summary>
    public string SubtitleSpeaker { get => _subtitleSpeaker; private set => Set(ref _subtitleSpeaker, value); }

    /// <summary>Who is speaking, in the picture's corner; empty unless the person asked for it.</summary>
    public string Speaker { get => _speaker; private set => Set(ref _speaker, value); }

    public string SpeakerName { get => _speakerName; private set => Set(ref _speakerName, value); }
    public IReadOnlyList<PlayerLineModel> Transcript { get => _transcript; private set => Set(ref _transcript, value); }

    /// <summary>The line of the transcript being heard, or null.</summary>
    public PlayerLineModel? CurrentLine { get => _currentLine; private set => Set(ref _currentLine, value); }

    /// <summary>The episode's named parts; none when its files name none.</summary>
    public IReadOnlyList<PlayerLineModel> Parts { get => _parts; private set => Set(ref _parts, value); }

    /// <summary>Whether the picture has the page's whole width, with the series and the transcript under it.</summary>
    public bool IsTheaterOn { get => _isTheaterOn; private set => Set(ref _isTheaterOn, value); }

    /// <summary>Whether there is a picture to widen and room to do it, without which neither its button nor its key is.</summary>
    public bool CanBeTheater { get => _canBeTheater; private set => Set(ref _canBeTheater, value); }

    /// <summary>Whether the transcript is in view beside the picture, and not the series.</summary>
    public bool IsTranscriptOpen { get => _isTranscriptOpen; private set => Set(ref _isTranscriptOpen, value); }

    public bool IsFinished { get => _isFinished; private set => Set(ref _isFinished, value); }
    public string FinishedName { get => _finishedName; private set => Set(ref _finishedName, value); }
    public bool IsLiked { get => _isLiked; private set => Set(ref _isLiked, value); }
    public bool IsDisliked { get => _isDisliked; private set => Set(ref _isDisliked, value); }
    public bool CanDownload { get => _canDownload; private set => Set(ref _canDownload, value); }
    public bool IsDownloading { get => _isDownloading; private set => Set(ref _isDownloading, value); }
    public bool IsDownloaded { get => _isDownloaded; private set => Set(ref _isDownloaded, value); }

    /// <summary>From 0 to 100.</summary>
    public double DownloadProgress { get => _downloadProgress; private set => Set(ref _downloadProgress, value); }

    public string DownloadName { get => _downloadName; private set => Set(ref _downloadName, value); }

    /// <summary>Null until the episode loads.</summary>
    public PlayerSettingsState? Settings { get => _settings; private set => Set(ref _settings, value); }

    /// <summary>The sleep timer picked, or the time it still has.</summary>
    public string SleepTimer { get => _sleepTimer; private set => Set(ref _sleepTimer, value); }

    public bool IsShortcutListOpen { get => _isShortcutListOpen; private set => Set(ref _isShortcutListOpen, value); }

    /// <summary>The episodes heard of a series just finished, until the person was told; null otherwise.</summary>
    public int? CelebratedCount { get => _celebratedCount; private set => Set(ref _celebratedCount, value); }

    /// <summary>The series on screen, whose end is what is celebrated.</summary>
    public string BookName => _state?.Loaded?.BookName ?? "";

    public int EpisodeNumber => _state?.Loaded?.EpisodeNumber ?? 0;

    public IReadOnlyList<ShortcutRow> ShortcutRows => _texts is { } texts
        ? PlayerShortcuts.RowsOf(OfferedShortcuts, texts.Strings)
        : [];

    private IReadOnlyList<PlayerShortcutState> OfferedShortcuts =>
        [.. (_state?.Loaded?.Shortcuts ?? []).Where(shortcut => CanBeTheater || shortcut.Shortcut != PlayerShortcut.THEATER_MODE)];

    /// <summary>Whether the page has room beside the picture now, which a narrow window and the full screen don't.</summary>
    public void SetTheaterRoom(bool hasRoom)
    {
        _hasTheaterRoom = hasRoom;
        DrawTheater();
    }

    public void UpdateTexts(AppTexts texts)
    {
        _texts = texts;
        // Their times are written in the app's language.
        (_drawnTranscript, _drawnParts) = ([], []);
        Draw();
    }

    public void Update(EpisodePlayerState state)
    {
        _state = state;
        Draw();
    }

    public void Move(PlayerFrameState frame)
    {
        _frame = frame;
        DrawFrame();
        FrameChanged?.Invoke(frame);
    }

    /// <summary>Plays or pauses, or plays one that ended, failed or stopped again.</summary>
    public Task PlayPauseAsync() => _state switch
    {
        { Loaded.Status: EpisodePlayerStatus.ENDED } => send(EpisodePlayerEvents.Replay),
        { Loaded.Status: EpisodePlayerStatus.FAILED } or { Stopped: not null } => send(EpisodePlayerEvents.Retry),
        { Loaded: { Status: not EpisodePlayerStatus.LOADING } or { HasPicture: true } } => send(EpisodePlayerEvents.PlayPause),
        _ => Task.CompletedTask,
    };

    public Task SkipBackwardAsync() => send(EpisodePlayerEvents.SkipBackward);

    public Task SkipForwardAsync() => send(EpisodePlayerEvents.SkipForward);

    public Task SeekAsync(double seconds) => send(EpisodePlayerEvents.Seek(seconds));

    public Task PreviousEpisodeAsync() => send(EpisodePlayerEvents.PreviousEpisode);

    public Task NextEpisodeAsync() => send(EpisodePlayerEvents.NextEpisode);

    public Task AcceptCoverAsync() => Cover?.OnAccept is { } answer ? send(answer) : Task.CompletedTask;

    public Task DismissCoverAsync() => Cover?.OnDismiss is { } answer ? send(answer) : Task.CompletedTask;

    public Task OpenEpisodeAsync(EpisodeModel episode) => send(EpisodePlayerEvents.OpenEpisode(episode.Number));

    public Task OpenLineAsync(PlayerLineModel line) => send(EpisodePlayerEvents.OpenLine(line.Number));

    public Task OpenPartAsync(PlayerLineModel part) => send(EpisodePlayerEvents.OpenPart(part.Number));

    public Task OpenReferenceAsync(string reference) => send(EpisodePlayerEvents.OpenReference(reference));

    public Task ShowTranscriptAsync(bool isOpen)
    {
        if (isOpen == IsTranscriptOpen) return Task.CompletedTask;
        _requestedTranscript = isOpen;
        IsTranscriptOpen = isOpen;
        return send(EpisodePlayerEvents.SetTranscriptOpen(isOpen));
    }

    public Task ToggleTheaterAsync() => send(EpisodePlayerEvents.SetTheater(!IsTheaterOn));

    public Task SendAsync(object screenEvent) => send(screenEvent);

    /// <summary>A second time on the same one takes it back, as the shared code decides.</summary>
    public Task VoteAsync(EpisodeVote vote) => send(EpisodePlayerEvents.Vote(vote));

    public Task ToggleFinishedAsync() => send(EpisodePlayerEvents.SetFinished(EpisodeNumber, !IsFinished));

    /// <summary>Downloads the episode or stops doing it.</summary>
    /// <returns>Whether it is on this PC already, which asks the person before it goes.</returns>
    public async Task<bool> ToggleDownloadAsync()
    {
        if (IsDownloaded) return true;
        await send(IsDownloading
            ? EpisodePlayerEvents.CancelDownload(EpisodeNumber)
            : EpisodePlayerEvents.Download(EpisodeNumber));
        return false;
    }

    public Task DeleteDownloadAsync(int episodeNumber) => send(EpisodePlayerEvents.DeleteDownload(episodeNumber));

    /// <summary>The episode's link, from where it is when that isn't its start.</summary>
    public string? LinkOf(bool isAtPosition) => isAtPosition ? _frame?.ShareLinkAtPosition : _state?.Loaded?.ShareLink;

    public Task ReportLinkAsync(bool isAtPosition) => send(EpisodePlayerEvents.LinkCopied(isAtPosition));

    /// <summary>What the page does itself for a key, or null once it was sent or for one that does nothing.</summary>
    /// <param name="key">As the shared code names it.</param>
    public async Task<PlayerShortcut?> PressAsync(string key, bool isRepeat)
    {
        if (FindShortcut(key) is not { } shortcut) return null;
        if (shortcut == PlayerShortcut.SEEK_TO_PERCENT)
        {
            // A held digit would go back to the same place over and over, which the shared code doesn't repeat either.
            if (!isRepeat) await send(EpisodePlayerEvents.PressPercent(int.Parse(key, CultureInfo.InvariantCulture) * 10));
            return null;
        }
        // Counted there too, though only the page can do it.
        await send(EpisodePlayerEvents.PressShortcut(shortcut, isRepeat));
        return shortcut is PlayerShortcut.FULL_SCREEN or PlayerShortcut.MINIMIZE && !isRepeat ? shortcut : null;
    }

    public PlayerShortcut? FindShortcut(string key) => PlayerShortcuts.Find(OfferedShortcuts, key);

    /// <summary>The seconds a key skips now, back when negative, or null for one that doesn't or with nowhere to skip to.</summary>
    public int? FindSkip(string key) =>
        _state?.Loaded?.Status is null or EpisodePlayerStatus.LOADING or EpisodePlayerStatus.FAILED
            ? null
            : FindShortcut(key) is { } found
                ? OfferedShortcuts.FirstOrDefault(shortcut => shortcut.Shortcut == found)?.SkippedSeconds
                : null;

    public Task DismissShortcutListAsync() => send(EpisodePlayerEvents.DismissShortcutList);

    public Task FinishCelebrationAsync(int episodeCount) => send(EpisodePlayerEvents.Celebrated(episodeCount));

    public Task SetShownAsync(bool isShown) => send(EpisodePlayerEvents.SetShown(isShown));

    public Task SetVisibleAsync(bool isVisible) => send(EpisodePlayerEvents.SetVisible(isVisible));

    public Task GoBackAsync() => _leave.LeaveAsync();

    public static string SpeedOf(float speed, AppStrings strings) =>
        strings.Get("episode_player_speed_value", speed.ToString("0.##", strings.Culture));

    public static string SleepTimerOf(SleepTimerOption option, AppStrings strings) => strings.Get(option switch
    {
        SleepTimerOption.FIFTEEN_MINUTES => "episode_player_sleep_timer_fifteen",
        SleepTimerOption.THIRTY_MINUTES => "episode_player_sleep_timer_thirty",
        SleepTimerOption.END_OF_CHAPTER => "episode_player_sleep_timer_end_of_episode",
        _ => "episode_player_sleep_timer_off",
    });

    private static string TimeOf(double seconds)
    {
        var time = TimeSpan.FromSeconds(Math.Floor(seconds));
        return time.ToString(time.TotalHours >= 1 ? @"h\:mm\:ss" : @"m\:ss", CultureInfo.InvariantCulture);
    }

    private void Draw()
    {
        if (_texts is not { } texts) return;
        var strings = texts.Strings;
        Cover = PlayerCover.From(_state, strings);
        DrawTheater();
        IsLoaded = _state?.Loaded is not null;
        PlayText = strings.Get(_state?.Loaded?.Status switch
        {
            EpisodePlayerStatus.PLAYING => "episode_player_pause",
            EpisodePlayerStatus.ENDED => "episode_mini_player_replay",
            _ => "episode_player_play",
        });
        if (_state?.Loaded is not { } loaded)
        {
            Clear();
            return;
        }
        Title = loaded.Title;
        IsPlaying = loaded.Status == EpisodePlayerStatus.PLAYING;
        IsBuffering = loaded is { Status: EpisodePlayerStatus.LOADING, HasPicture: true };
        CanPlay = loaded.Status is EpisodePlayerStatus.PLAYING or EpisodePlayerStatus.PAUSED;
        Duration = Math.Max(1, loaded.DurationSeconds);
        HasPrevious = loaded.HasPrevious;
        HasNext = loaded.Next is not null;
        // An answer to an earlier pick must not undo the last one.
        if (_requestedTranscript is null || _requestedTranscript == loaded.IsTranscriptOpen)
        {
            _requestedTranscript = null;
            IsTranscriptOpen = loaded.IsTranscriptOpen;
        }
        IsAudioOnly = loaded.IsAudioOnly;
        Settings = loaded.Settings;
        IsShortcutListOpen = loaded.IsShortcutListOpen;
        DrawDetails(loaded, strings);
        DrawActions(loaded, strings);
        DrawLines(loaded);
        Episodes.Match(
            [.. loaded.Episodes.Select(episode => episode.Number)],
            episode => episode.Number,
            number => new EpisodeModel("", number));
        for (var i = 0; i < loaded.Episodes.Count; i++) Episodes[i].Update(loaded.Episodes[i], loaded.BookName, false, strings);
        CelebratedCount = loaded.CelebratedCount;
        DrawFrame();
    }

    // With its audio alone there is nothing to widen; what the person picked is back with the video.
    private void DrawTheater()
    {
        CanBeTheater = _hasTheaterRoom && _state?.Loaded?.IsAudioOnly != true;
        IsTheaterOn = CanBeTheater && _state?.IsTheaterOn == true;
    }

    // Nothing of an episode that is gone, whose place could be taken for the next one's.
    private void Clear()
    {
        _frame = null;
        _requestedTranscript = null;
        (_drawnTranscript, _drawnParts) = ([], []);
        (Transcript, Parts, CurrentLine) = ([], [], null);
        Episodes.Clear();
        Title = _state?.Stopped?.Title ?? "";
        (IsPlaying, IsBuffering, CanPlay, HasPrevious, HasNext) = (false, false, false, false, false);
        (Position, Time, Subtitle, Speaker) = (0, "", "", "");
        (SubtitleSpeaker, SpeakerName, Settings) = ("", "", null);
        (IsShortcutListOpen, CelebratedCount) = (false, null);
    }

    private void DrawDetails(LoadedEpisodePlayerState state, AppStrings strings)
    {
        var chapters = (state.FirstChapter, state.LastChapter) switch
        {
            ({ } first, { } last) when first == last => strings.Get("episode_player_chapter", state.BookName, first),
            ({ } first, { } last) => strings.Get("episode_player_chapters", state.BookName, first, last),
            _ => state.BookName,
        };
        var place = EpisodeTexts.NumberInFullOf(state.EpisodeNumber, state.EpisodeCount, strings);
        // The minutes the series' row has, so the two agree; the audio's own until the series loads.
        var minutes = state.Episodes.FirstOrDefault(episode => episode.Number == state.EpisodeNumber)?.Minutes
            ?? (int)Math.Ceiling(state.DurationSeconds / 60);
        Details = $"{chapters} · {place} · {strings.Get("episodes_duration_minutes", minutes)}";
    }

    private void DrawActions(LoadedEpisodePlayerState state, AppStrings strings)
    {
        IsFinished = state.IsFinished;
        FinishedName = strings.Get(state.IsFinished ? "episodes_mark_not_listened" : "episodes_mark_listened");
        (IsLiked, IsDisliked) = (state.Vote == EpisodeVote.LIKE, state.Vote == EpisodeVote.DISLIKE);
        CanDownload = state.Download != EpisodeDownload.Unavailable;
        IsDownloading = state.Download == EpisodeDownload.Downloading;
        IsDownloaded = state.Download == EpisodeDownload.Downloaded;
        DownloadProgress = state.DownloadPercent;
        DownloadName = EpisodeTexts.DownloadOf(
            state.Download,
            state.DownloadPercent,
            state.BookName,
            state.EpisodeNumber,
            strings);
    }

    // Again only for another episode or language: a list made again would lose its place.
    private void DrawLines(LoadedEpisodePlayerState state)
    {
        if (!_drawnTranscript.SequenceEqual(state.Transcript))
        {
            _drawnTranscript = state.Transcript;
            CurrentLine = null;
            Transcript =
            [
                .. state.Transcript.Select(line =>
                    new PlayerLineModel(line.Number, TimeOf(line.StartSeconds), line.SpeakerName, line.Text)),
            ];
        }
        if (_drawnParts.SequenceEqual(state.Parts)) return;
        _drawnParts = state.Parts;
        Parts = [.. state.Parts.Select(part => new PlayerLineModel(part.LineNumber, TimeOf(part.StartSeconds), "", part.Title))];
    }

    private void DrawFrame()
    {
        if (_frame is not { } frame || _texts is not { } texts || _state?.Loaded is not { } loaded) return;
        var strings = texts.Strings;
        Position = Math.Min(frame.PositionSeconds, Duration);
        Time = strings.Get("episode_player_time", TimeOf(frame.PositionSeconds), TimeOf(loaded.DurationSeconds));
        Subtitle = frame.Subtitle?.Text ?? "";
        SubtitleSpeaker = frame.Subtitle?.SpeakerName is { } name ? strings.Get("episode_player_subtitle_speaker", name) : "";
        Speaker = frame.SpeakerName ?? "";
        SpeakerName = frame.SpeakerName is { } speaker ? strings.Get("episode_player_speaking", speaker) : "";
        SleepTimer = frame.SleepTimerSeconds is { } left
            ? strings.Get("episode_player_sleep_timer_remaining", TimeOf(left))
            : SleepTimerOf(loaded.Settings.SleepTimer, strings);
        var line = Transcript.FirstOrDefault(line => line.Number == frame.LineNumber);
        if (line != CurrentLine)
        {
            if (CurrentLine is { } last) last.IsCurrent = false;
            if (line is not null) line.IsCurrent = true;
            CurrentLine = line;
        }
        for (var i = 0; i < Parts.Count; i++) Parts[i].IsCurrent = i == frame.PartIndex;
    }
}
