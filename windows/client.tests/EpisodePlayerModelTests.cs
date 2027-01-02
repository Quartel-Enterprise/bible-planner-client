using BiblePlanner.Client.Episodes;
using BiblePlanner.Client.Listening;
using BiblePlanner.Client.Localization;
using Xunit;

namespace BiblePlanner.Client.Tests;

public sealed class EpisodePlayerModelTests
{
    private static readonly PlayerSettingsState Settings =
        new(true, false, true, "en", ["en", "es"], 1, [1, 1.25f], SleepTimerOption.OFF, [SleepTimerOption.OFF]);
    private static readonly EpisodeState Row =
        new(2, "The fall", null, 3, 5, 15, 0, false, false, EpisodePlayback.PLAYING, EpisodeDownload.None, 0);
    private static readonly LoadedEpisodePlayerState Fall = new(
        "Genesis",
        EpisodeNumber: 2,
        EpisodeCount: 16,
        "The fall",
        FirstChapter: 3,
        LastChapter: 5,
        EpisodePlayerStatus.PLAYING,
        IsOffline: false,
        HasPicture: true,
        DurationSeconds: 840,
        IsAudioOnly: false,
        IsTranscriptOpen: false,
        Transcript: [new(1, "Ana", 0, "Hello"), new(2, "Leo", 65, "Hi")],
        Parts: [new(1, "The garden", 0), new(2, "The snake", 65)],
        Episodes: [Row],
        IsFinished: false,
        Vote: null,
        EpisodeDownload.None,
        DownloadPercent: 0,
        "https://example.com/2",
        HasPrevious: true,
        new NextEpisodeState(3, "The flood", false),
        CountdownSeconds: null,
        CelebratedCount: null,
        Settings,
        Shortcuts:
        [
            new(PlayerShortcut.PLAY_PAUSE, ["space", "k"]),
            new(PlayerShortcut.SEEK_TO_PERCENT, ["0", "3"]),
            new(PlayerShortcut.NEXT_EPISODE, ["shift+n"]),
            new(PlayerShortcut.FULL_SCREEN, ["f"]),
            new(PlayerShortcut.MUTE, ["m"]),
            new(PlayerShortcut.SLOWER, []),
        ],
        IsShortcutListOpen: false);
    private static readonly PlayerFrameState Frame = new(65.4, [], [], null, null, 2, 1, null, "https://example.com/2?t=65");

    private readonly Recorder _recorder = new();
    private readonly EpisodePlayerModel _model;

    public EpisodePlayerModelTests()
    {
        _model = new EpisodePlayerModel(_recorder.SendAsync);
        _model.UpdateTexts(Recorder.Texts());
    }

    [Fact]
    public void Shows_the_episode()
    {
        Show(Fall);

        Assert.Equal(("The fall", "Genesis 3–5 · Episode 2 of 16 · 15 min"), (_model.Title, _model.Details));
        Assert.Equal((true, true, "Pause", 840), (_model.IsPlaying, _model.CanPlay, _model.PlayText, _model.Duration));
        Assert.Equal((true, true, 2), (_model.HasPrevious, _model.HasNext, Assert.Single(_model.Episodes).Number));
        Assert.Null(_model.Cover);
    }

    [Theory]
    [InlineData(3, 3, 16, "Genesis 3 · Episode 2 of 16 · 14 min")]
    [InlineData(null, null, null, "Genesis · Episode 2 · 14 min")]
    public void Says_what_it_knows_until_the_series_loads(int? first, int? last, int? count, string details)
    {
        Show(Fall with { FirstChapter = first, LastChapter = last, EpisodeCount = count, Episodes = [] });

        Assert.Equal(details, _model.Details);
        Assert.Empty(_model.Episodes);
    }

    [Fact]
    public void Follows_the_episode()
    {
        Show(Fall with { Settings = Settings with { SleepTimer = SleepTimerOption.FIFTEEN_MINUTES } });
        var frames = 0;
        _model.FrameChanged += _ => frames++;
        _model.Move(Frame with { Subtitle = new("Hi", "Leo"), SpeakerName = "Leo", SleepTimerSeconds = 899 });

        Assert.Equal((65.4, "1:05 / 14:00", "1:05"), (_model.Position, _model.Time, _model.PositionText));
        Assert.Equal(("Hi", "Leo:", "Leo", "Leo speaking"), (_model.Subtitle, _model.SubtitleSpeaker, _model.Speaker, _model.SpeakerName));
        Assert.Equal("14:59 left", _model.SleepTimer);
        Assert.Equal((2, 1), (_model.CurrentLine!.Number, frames));
        Assert.Equal([false, true], _model.Transcript.Select(line => line.IsCurrent));
        Assert.Equal([false, true], _model.Parts.Select(part => part.IsCurrent));
    }

    [Fact]
    public void Keeps_the_transcript_while_only_the_rest_changes()
    {
        Show(Fall);
        var (transcript, parts) = (_model.Transcript, _model.Parts);
        Show(Fall with { Status = EpisodePlayerStatus.PAUSED, Transcript = [.. Fall.Transcript], Parts = [.. Fall.Parts] });
        Assert.Same(transcript, _model.Transcript);
        Assert.Same(parts, _model.Parts);

        Show(Fall with { Transcript = [new(1, "Ana", 0, "Hola")] });
        Assert.Equal("Ana: Hola", Assert.Single(_model.Transcript).ToString());
    }

    [Fact]
    public void Says_that_it_loads()
    {
        Assert.True(_model.Cover!.IsLoading);
        Show(Fall with { Status = EpisodePlayerStatus.LOADING, HasPicture = false });
        Assert.True(_model.Cover!.IsLoading);

        // The sound on its way again, with the picture there.
        Show(Fall with { Status = EpisodePlayerStatus.LOADING });
        Assert.Equal((null, true, false), (_model.Cover, _model.IsBuffering, _model.CanPlay));
    }

    [Theory]
    [InlineData(true, "No connection")]
    [InlineData(false, "Couldn't load this episode")]
    public async Task Offers_another_try_at_one_that_failed(bool isOffline, string title)
    {
        Show(Fall with { Status = EpisodePlayerStatus.FAILED, IsOffline = isOffline });
        await _model.AcceptCoverAsync();

        Assert.Equal((title, "Try again", ""), (_model.Cover!.Title, _model.Cover.Accept, _model.Cover.Dismiss));
        Assert.Equal(["""{"type":"retry"}"""], _recorder.Sent);
    }

    [Theory]
    [InlineData("The fall", "The fall")]
    [InlineData(null, "Genesis · Ep. 2")]
    public async Task Offers_to_play_one_that_stopped_again(string? title, string shown)
    {
        _model.Update(new EpisodePlayerState(new("Genesis", 2, title), null, false));
        await _model.AcceptCoverAsync();

        Assert.Equal((shown, "Play", false), (_model.Cover!.Title, _model.Cover.Accept, _model.IsLoaded));
        Assert.Equal(["""{"type":"retry"}"""], _recorder.Sent);
    }

    [Fact]
    public async Task Offers_the_video_back_from_its_audio()
    {
        Show(Fall with { IsAudioOnly = true });
        await _model.AcceptCoverAsync();
        await _model.DismissCoverAsync();

        Assert.Equal(("Audio only", "Back to video"), (_model.Cover!.Title, _model.Cover.Dismiss));
        Assert.Equal(["""{"type":"setAudioOnly","isOn":false}"""], _recorder.Sent);
    }

    [Theory]
    [InlineData(null, false, "Episode 3", "Listen now", "Listen again", "replay")]
    [InlineData(5, false, "Episode 3 · starts in 5 s", "Listen now", "Cancel", "cancelCountdown")]
    [InlineData(5, true, "Episode 3 · Pro", "See Pro", "Listen again", "replay")]
    public async Task Goes_on_to_the_next_episode(int? seconds, bool isLocked, string kicker, string accept, string dismiss, string sent)
    {
        Show(Fall with { Status = EpisodePlayerStatus.ENDED, CountdownSeconds = seconds, Next = new(3, "The flood", isLocked) });
        await _model.AcceptCoverAsync();
        await _model.DismissCoverAsync();

        var cover = _model.Cover!;
        Assert.Equal((kicker, "Next: The flood", accept, dismiss), (cover.Kicker, cover.Title, cover.Accept, cover.Dismiss));
        Assert.Equal(["""{"type":"nextEpisode"}""", $$"""{"type":"{{sent}}"}"""], _recorder.Sent);
    }

    [Fact]
    public async Task Offers_the_last_episode_again()
    {
        Show(Fall with { Status = EpisodePlayerStatus.ENDED, Next = null });
        await _model.AcceptCoverAsync();

        Assert.Equal(("Episode finished", "Listen again", false), (_model.Cover!.Title, _model.Cover.Accept, _model.HasNext));
        Assert.Equal(["""{"type":"replay"}"""], _recorder.Sent);
    }

    [Theory]
    [InlineData("k", null, """{"type":"pressShortcut","shortcut":"PLAY_PAUSE","isRepeat":false}""")]
    [InlineData("3", null, """{"type":"pressPercent","percent":30}""")]
    [InlineData("f", PlayerShortcut.FULL_SCREEN, """{"type":"pressShortcut","shortcut":"FULL_SCREEN","isRepeat":false}""")]
    public async Task Does_what_a_key_is_for(string key, PlayerShortcut? own, string sent)
    {
        Show(Fall);

        Assert.Equal(own, await _model.PressAsync(key, isRepeat: false));
        Assert.Equal([sent], _recorder.Sent);
    }

    [Theory]
    [InlineData(EpisodePlayerStatus.PLAYING, "left", -5)]
    [InlineData(EpisodePlayerStatus.PAUSED, "left", -5)]
    [InlineData(EpisodePlayerStatus.ENDED, "left", -5)]
    [InlineData(EpisodePlayerStatus.LOADING, "left", null)]
    [InlineData(EpisodePlayerStatus.FAILED, "left", null)]
    [InlineData(EpisodePlayerStatus.PLAYING, "k", null)]
    [InlineData(EpisodePlayerStatus.PLAYING, "z", null)]
    public void Says_how_far_a_key_skips(EpisodePlayerStatus status, string key, int? seconds)
    {
        Assert.Null(_model.FindSkip(key));

        Show(Fall with { Status = status, Shortcuts = [.. Fall.Shortcuts, new(PlayerShortcut.SKIP_BACKWARD_SHORT, ["left"], -5)] });

        Assert.Equal(seconds, _model.FindSkip(key));
    }

    [Theory]
    [InlineData(false, "left")]
    [InlineData(true, "shift+left")]
    public void Names_a_key_that_types_nothing(bool isShiftHeld, string name) =>
        Assert.Equal(name, PlayerShortcuts.NameOf("left", isShiftHeld));

    [Theory]
    [InlineData("m")]
    [InlineData("z")]
    public async Task Ignores_a_key_that_does_nothing_here(string key)
    {
        Show(Fall);

        Assert.Null(await _model.PressAsync(key, isRepeat: false));
        Assert.Empty(_recorder.Sent);
    }

    [Fact]
    public async Task Changes_the_screen_once_for_a_held_key()
    {
        Show(Fall);

        Assert.Null(await _model.PressAsync("f", isRepeat: true));
    }

    [Fact]
    public async Task Goes_to_a_point_once_for_a_held_digit()
    {
        Show(Fall);

        await _model.PressAsync("3", isRepeat: false);
        await _model.PressAsync("3", isRepeat: true);

        Assert.Equal(["""{"type":"pressPercent","percent":30}"""], _recorder.Sent);
    }

    [Theory]
    [InlineData(' ', false, "space")]
    [InlineData('N', true, "shift+n")]
    [InlineData('n', false, "n")]
    [InlineData('N', false, "n")]
    [InlineData('n', true, "shift+n")]
    [InlineData('?', true, "?")]
    public void Names_a_key_by_what_it_types_and_whether_shift_is_held(char character, bool isShiftHeld, string name) =>
        Assert.Equal(name, PlayerShortcuts.NameOf(character, isShiftHeld));

    [Fact]
    public void Leaves_nothing_of_an_episode_that_stopped()
    {
        Show(Fall with { Status = EpisodePlayerStatus.LOADING, IsShortcutListOpen = true, CelebratedCount = 16 });
        _model.Move(Frame with { Subtitle = new("Hi", null) });
        _model.Update(new EpisodePlayerState(new("Genesis", 2, "The fall"), null, false));

        Assert.Equal((false, false, false, false), (_model.IsBuffering, _model.HasNext, _model.HasPrevious, _model.IsShortcutListOpen));
        Assert.Equal((0, "", null), (_model.Position, _model.Subtitle, _model.CelebratedCount));
        Assert.Empty(_model.Transcript);
        Assert.Empty(_model.Episodes);
        Assert.Null(_model.Settings);

        // The next one starts from its own place, however short it is.
        Show(Fall with { DurationSeconds = 30 });
        Assert.Equal((30, 0), (_model.Duration, _model.Position));
    }

    [Theory]
    [InlineData(EpisodePlayerStatus.PLAYING, true, "Pause", "playPause")]
    [InlineData(EpisodePlayerStatus.PAUSED, true, "Play", "playPause")]
    [InlineData(EpisodePlayerStatus.LOADING, true, "Play", "playPause")]
    [InlineData(EpisodePlayerStatus.LOADING, false, "Play", null)]
    [InlineData(EpisodePlayerStatus.FAILED, false, "Play", "retry")]
    [InlineData(EpisodePlayerStatus.ENDED, true, "Listen again", "replay")]
    public async Task Plays_from_wherever_the_episode_is(EpisodePlayerStatus status, bool hasPicture, string text, string? sent)
    {
        Show(Fall with { Status = status, HasPicture = hasPicture });
        await _model.PlayPauseAsync();

        Assert.Equal(text, _model.PlayText);
        Assert.Equal(sent is null ? [] : [$$"""{"type":"{{sent}}"}"""], _recorder.Sent);
    }

    [Fact]
    public void Lists_the_keys_the_app_has()
    {
        Show(Fall);

        Assert.Equal(
            [
                new ShortcutRow("Play or pause", "Space or K"),
                new ShortcutRow("Go to a point in the episode (0–90%)", "0 to 9"),
                new ShortcutRow("Next episode", "Shift + N"),
                new ShortcutRow("Full screen", "F"),
            ],
            _model.ShortcutRows);
    }

    [Fact]
    public void Has_a_name_for_every_shortcut()
    {
        var all = Enum.GetValues<PlayerShortcut>().Select(shortcut => new PlayerShortcutState(shortcut, ["home", "end", "left"])).ToArray();

        Assert.Equal(all.Length - 3, PlayerShortcuts.RowsOf(all, new AppStrings("en")).Count);
    }

    [Fact]
    public async Task Asks_before_a_download_goes()
    {
        Show(Fall);
        Assert.False(await _model.ToggleDownloadAsync());
        Show(Fall with { Download = EpisodeDownload.Downloading, DownloadPercent = 30 });
        Assert.Equal(("Cancel download, 30%", 30), (_model.DownloadName, _model.DownloadProgress));
        Assert.False(await _model.ToggleDownloadAsync());
        Show(Fall with { Download = EpisodeDownload.Downloaded });
        Assert.True(await _model.ToggleDownloadAsync());
        await _model.DeleteDownloadAsync(2);

        Assert.Equal(
            [
                """{"type":"download","episodeNumber":2}""",
                """{"type":"cancelDownload","episodeNumber":2}""",
                """{"type":"deleteDownload","episodeNumber":2}""",
            ],
            _recorder.Sent);
    }

    [Fact]
    public async Task Gives_the_link_of_the_episode_or_of_where_it_is()
    {
        Assert.Null(_model.LinkOf(isAtPosition: false));
        Show(Fall);
        _model.Move(Frame);
        await _model.ReportLinkAsync(isAtPosition: true);

        Assert.Equal(("https://example.com/2", "https://example.com/2?t=65"), (_model.LinkOf(false), _model.LinkOf(true)));
        Assert.Equal(["""{"type":"linkCopied","hasStartTime":true}"""], _recorder.Sent);
    }

    [Fact]
    public async Task Tells_the_tab_only_when_it_changes()
    {
        Show(Fall);
        await _model.ShowTranscriptAsync(isOpen: false);
        Assert.Empty(_recorder.Sent);
        await _model.ShowTranscriptAsync(isOpen: true);

        Assert.Equal(["""{"type":"setTranscriptOpen","isOn":true}"""], _recorder.Sent);
    }

    [Fact]
    public async Task Keeps_the_last_tab_picked_over_an_older_answer()
    {
        Show(Fall);
        await _model.ShowTranscriptAsync(isOpen: true);
        await _model.ShowTranscriptAsync(isOpen: false);
        Show(Fall with { IsTranscriptOpen = true });
        Assert.False(_model.IsTranscriptOpen);
        Show(Fall);
        Show(Fall with { IsTranscriptOpen = true });

        Assert.True(_model.IsTranscriptOpen);
        Assert.Equal(2, _recorder.Sent.Count);
    }

    [Fact]
    public async Task Gives_the_picture_the_whole_width_and_takes_it_back()
    {
        _model.SetTheaterRoom(hasRoom: true);
        await _model.ToggleTheaterAsync();
        _model.Update(new EpisodePlayerState(null, null, true));
        Assert.True(_model.IsTheaterOn);
        await _model.ToggleTheaterAsync();

        Assert.Equal(["""{"type":"setTheater","isOn":true}""", """{"type":"setTheater","isOn":false}"""], _recorder.Sent);
    }

    [Theory]
    [InlineData(true, false, true)]
    [InlineData(false, false, false)]
    [InlineData(true, true, false)]
    public void Has_no_theater_without_room_or_a_picture(bool hasRoom, bool isAudioOnly, bool canBeTheater)
    {
        var state = Fall with { IsAudioOnly = isAudioOnly, Shortcuts = [new(PlayerShortcut.THEATER_MODE, ["t"])] };
        _model.Update(new EpisodePlayerState(null, state, true));
        _model.SetTheaterRoom(hasRoom);

        Assert.Equal((canBeTheater, canBeTheater), (_model.CanBeTheater, _model.IsTheaterOn));
        Assert.Equal(canBeTheater ? PlayerShortcut.THEATER_MODE : null, _model.FindShortcut("t"));
        Assert.Equal(canBeTheater ? 1 : 0, _model.ShortcutRows.Count);
    }

    [Fact]
    public async Task Marks_the_episode_and_votes_on_it()
    {
        Show(Fall with { IsFinished = true, Vote = EpisodeVote.LIKE });
        Assert.Equal((true, false, "Mark as not completed"), (_model.IsLiked, _model.IsDisliked, _model.FinishedName));
        await _model.ToggleFinishedAsync();
        await _model.VoteAsync(EpisodeVote.DISLIKE);

        Assert.Equal(
            ["""{"type":"setFinished","episodeNumber":2,"isFinished":false}""", """{"type":"vote","vote":"DISLIKE"}"""],
            _recorder.Sent);
    }

    [Theory]
    [InlineData(SleepTimerOption.OFF, "Off")]
    [InlineData(SleepTimerOption.FIFTEEN_MINUTES, "15 minutes")]
    [InlineData(SleepTimerOption.THIRTY_MINUTES, "30 minutes")]
    [InlineData(SleepTimerOption.END_OF_CHAPTER, "End of episode")]
    public void Names_the_sleep_timers(SleepTimerOption option, string name) =>
        Assert.Equal(name, EpisodePlayerModel.SleepTimerOf(option, new AppStrings("en")));

    [Fact]
    public void Writes_the_speed_as_the_language_does()
    {
        Assert.Equal("1.25×", EpisodePlayerModel.SpeedOf(1.25f, new AppStrings("en")));
        Assert.Equal("1,25×", EpisodePlayerModel.SpeedOf(1.25f, new AppStrings("pt-BR")));
    }

    [Fact]
    public void Draws_the_words_over_the_picture_again_only_when_they_change()
    {
        StageElementState Verse(string text) =>
            new(StageElementKind.Grid, null, text, null, [new("Day 1", [new("Light", null)])], [1], [new("An item", null)]);

        Assert.True(StageElements.AreSame(Verse("A"), Verse("A")));
        Assert.False(StageElements.AreSame(Verse("A"), Verse("B")));
        Assert.False(StageElements.AreSame(Verse("A"), Verse("A") with { HighlightedColumns = [2] }));
        Assert.False(StageElements.AreSame(Verse("A"), Verse("A") with { Rows = [new("Day 1", [new("Sky", null)])] }));
    }

    private void Show(LoadedEpisodePlayerState state) => _model.Update(new EpisodePlayerState(null, state, false));
}
