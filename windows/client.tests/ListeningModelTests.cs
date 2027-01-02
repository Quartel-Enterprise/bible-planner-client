using BiblePlanner.Client.Listening;
using BiblePlanner.Client.Reader;
using BiblePlanner.Client.Verses;
using Xunit;

namespace BiblePlanner.Client.Tests;

public sealed class ListeningModelTests
{
    private static readonly ListeningSessionState Session = new(
        "GEN",
        ChapterNumber: 2,
        VerseNumber: 1,
        VerseText: "A verse",
        Word: null,
        VerseIndex: 0,
        VerseCount: 25,
        ListeningStatus.PLAYING,
        Progress: 0.25,
        Elapsed: "1:05",
        Remaining: "2:10",
        Total: "3:15",
        VersionId: "NVI",
        Version: "NVI",
        Day: null,
        LockedChapter: null);

    private static readonly PlayerState Player = new(
        Session,
        Previous: new ChapterLinkState("GEN", 1),
        Next: new ChapterLinkState("GEN", 3),
        Speed: 1.25,
        Speeds: [0.75, 1, 1.25],
        new SleepTimerState(SleepTimerOption.OFF, null),
        IsAutoNextOn: true,
        IsWordHighlightOn: false,
        CanSkip: true,
        SkipKeys: [new("left", -5), new("l", 10)]);

    private readonly Recorder _shared = new();
    private readonly MiniPlayerModel _bar = new();
    private readonly PlayerPageModel _player;

    public ListeningModelTests()
    {
        _bar.UpdateTexts(Recorder.Texts());
        _bar.Connect(_shared.SendAsync);
        _player = new PlayerPageModel(_shared.SendAsync);
        _player.UpdateTexts(Recorder.Texts());
    }

    [Fact]
    public void Shows_the_bar_only_while_something_plays_and_not_over_the_player()
    {
        Assert.False(_bar.IsShown);

        _bar.Update(new MiniPlayerState(Session));
        Assert.True(_bar.IsShown);

        _bar.Cover(true);
        Assert.False(_bar.IsShown);

        _bar.Cover(false);
        _bar.Update(new MiniPlayerState((ListeningSessionState?)null));
        Assert.False(_bar.IsShown);
    }

    [Fact]
    public void Hides_the_bar_on_another_process()
    {
        _bar.Update(new MiniPlayerState(Session));

        _bar.Connect(_shared.SendAsync);

        Assert.False(_bar.IsShown);
    }

    [Theory]
    [InlineData(ListeningStatus.PLAYING, 25, "NVI · 2:10 left", "Pause", true)]
    [InlineData(ListeningStatus.PREPARING, 25, "Preparing the voice…", "Pause", true)]
    [InlineData(ListeningStatus.PAUSED, 25, "Paused · 2:10 left", "Play", false)]
    [InlineData(ListeningStatus.PAUSED, 0, "Paused · click play to listen", "Play", false)]
    [InlineData(ListeningStatus.INTERRUPTED, 25, "Audio interrupted", "Resume", false)]
    [InlineData(ListeningStatus.FINISHED, 25, "Chapter finished · click play to hear it again", "Play", false)]
    public void Says_how_the_chapter_goes(ListeningStatus status, int verses, string subtitle, string play, bool isPlaying)
    {
        _bar.Update(new MiniPlayerState(Session with { Status = status, VerseCount = verses }));

        Assert.Equal(("Genesis 2:1", subtitle), (_bar.Title, _bar.Subtitle));
        Assert.Equal((play, isPlaying, true, ""), (_bar.PlayText, _bar.IsPlaying, _bar.CanPlay, _bar.Action));
        Assert.Equal(25, _bar.Progress);
    }

    [Fact]
    public void Says_which_of_todays_chapters_plays()
    {
        _bar.Update(new MiniPlayerState(Session with { VerseNumber = null, Day = new ListeningDayState(2, 3) }));

        Assert.Equal(("Genesis 2", "Today's reading · 2 of 3 · 2:10 left"), (_bar.Title, _bar.Subtitle));
    }

    [Theory]
    [InlineData(ListeningStatus.NEEDS_CONNECTION, "No connection", "Try again")]
    [InlineData(ListeningStatus.NEEDS_SIGN_IN, "Sign in to listen", "Sign in")]
    [InlineData(ListeningStatus.VERSION_UNAVAILABLE, "No narration for NVI", "")]
    [InlineData(ListeningStatus.AUDIO_UNAVAILABLE, "Audio unavailable", "Try again")]
    [InlineData(ListeningStatus.NARRATION_PAUSED, "Narration paused for now", "")]
    [InlineData(ListeningStatus.LIMIT_REACHED, "You've used today's free listening", "")]
    public async Task Says_why_a_chapter_does_not_play(ListeningStatus status, string title, string action)
    {
        var stopped = Session with { Status = status };
        _bar.Update(new MiniPlayerState(stopped));
        _player.Update(Player with { Session = stopped });

        Assert.Equal((title, action, false), (_bar.Title, _bar.Action, _bar.CanPlay));
        Assert.Equal((title, action, false), (_player.ProblemTitle, _player.Action, _player.CanPlay));
        await _bar.ActAsync();
        await _player.ActAsync();
        Assert.Equal(["""{"type":"solve"}""", """{"type":"solve"}"""], _shared.Sent);
    }

    [Fact]
    public async Task Unlocks_the_chapter_that_comes_next()
    {
        var locked = Session with { Status = ListeningStatus.NEXT_LOCKED, LockedChapter = new ChapterLinkState("EXO", 1) };
        _bar.Update(new MiniPlayerState(locked));
        _player.Update(Player with { Session = locked });

        Assert.Equal(("Continue in Exodus 1", "Unlock"), (_bar.Title, _bar.Action));
        await _bar.ActAsync();
        await _player.ActAsync();
        Assert.Equal(["""{"type":"unlock"}""", """{"type":"unlock"}"""], _shared.Sent);
    }

    [Fact]
    public async Task Skips_with_the_keys_of_the_shared_code()
    {
        Assert.Null(_player.FindSkip("left"));

        _player.Update(Player);
        Assert.Equal((-5, 10, null), (_player.FindSkip("left"), _player.FindSkip("l"), _player.FindSkip("shift+l")));
        await _player.SkipByAsync(-5, isRepeat: true);

        Assert.Equal(["""{"type":"skipBy","seconds":-5,"isRepeat":true}"""], _shared.Sent);
    }

    [Fact]
    public async Task Skips_nothing_without_a_position()
    {
        _player.Update(Player with { CanSkip = false });
        await _player.SkipByAsync(-5, isRepeat: false);

        // Still the player's key, so the slider in focus doesn't take it.
        Assert.Equal((false, -5), (_player.CanSkip, _player.FindSkip("left")));
        Assert.Empty(_shared.Sent);
    }

    [Fact]
    public void Shows_the_chapter_in_the_player()
    {
        _player.Update(Player with { Session = Session with { Day = new ListeningDayState(1, 3) } });

        Assert.Equal(("Today's reading · 1 of 3 chapters", "Genesis 2"), (_player.Day, _player.Title));
        Assert.Equal(("NVI version · 25 verses · 3:15", "Verse 1 of 25", "A verse"), (_player.Subtitle, _player.Verse, _player.VerseText));
        Assert.Equal(("1:05", "-2:10", 25), (_player.Elapsed, _player.Remaining, _player.Progress));
        Assert.Equal(("Genesis 1", "Genesis 3", "Pause"), (_player.Previous, _player.Next, _player.PlayText));
        Assert.Equal(["0.75×", "1×", "1.25×"], _player.Speeds);
        Assert.Equal((2, 0, ""), (_player.SpeedIndex, _player.SleepIndex, _player.SleepText));
        Assert.Equal("When it ends, moves on to Genesis 3", _player.AutoNextText);
        Assert.Equal("Only the verse being read is marked", _player.HighlightText);
    }

    [Fact]
    public void Keeps_the_same_choices_while_the_voice_goes_on()
    {
        _player.Update(Player);
        var (speeds, options) = (_player.Speeds, _player.SleepOptions);

        _player.Update(Player with { Session = Session with { Progress = 0.3 } });

        Assert.Same(speeds, _player.Speeds);
        Assert.Same(options, _player.SleepOptions);
    }

    [Fact]
    public void Says_when_it_pauses_by_itself()
    {
        _player.Update(Player with { SleepTimer = new SleepTimerState(SleepTimerOption.FIFTEEN_MINUTES, "14:59") });
        Assert.Equal((1, "Pauses in 14:59"), (_player.SleepIndex, _player.SleepText));

        _player.Update(Player with { SleepTimer = new SleepTimerState(SleepTimerOption.END_OF_CHAPTER, null) });
        Assert.Equal((3, "Stops at the end of this chapter"), (_player.SleepIndex, _player.SleepText));
    }

    [Theory]
    [InlineData(false, true)]
    [InlineData(true, false)]
    public void Stops_at_the_end_with_nothing_to_go_on_to(bool isAutoNextOn, bool hasNext)
    {
        _player.Update(Player with { IsAutoNextOn = isAutoNextOn, Next = hasNext ? Player.Next : null });

        Assert.Equal("Stops at the end of this chapter", _player.AutoNextText);
    }

    [Fact]
    public async Task Sends_only_the_choices_that_change_something()
    {
        _player.Update(Player);

        await _player.SelectSpeedAsync(-1);
        await _player.SelectSpeedAsync(2);
        await _player.SelectSpeedAsync(0);
        await _player.SelectSleepTimerAsync(0);
        await _player.SelectSleepTimerAsync(3);
        await _player.SetAutoNextAsync(true);
        await _player.SetAutoNextAsync(false);
        await _player.SetWordHighlightAsync(false);
        await _player.SetWordHighlightAsync(true);
        await _player.SeekAsync(50);

        Assert.Equal(
            [
                """{"type":"setSpeed","speed":0.75}""",
                """{"type":"setSleepTimer","option":"END_OF_CHAPTER"}""",
                """{"type":"setAutoNext","isOn":false}""",
                """{"type":"setWordHighlight","isOn":true}""",
                """{"type":"seek","fraction":0.5}""",
            ],
            _shared.Sent);
    }

    [Fact]
    public void Keeps_the_last_chapter_while_the_player_leaves()
    {
        _player.Update(Player);

        _player.Update(Player with { Session = null });

        Assert.Equal("Genesis 2", _player.Title);
    }
}
