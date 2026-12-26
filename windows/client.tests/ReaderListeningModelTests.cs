using BiblePlanner.Client.Listening;
using BiblePlanner.Client.Reader;
using BiblePlanner.Client.Verses;
using Xunit;

namespace BiblePlanner.Client.Tests;

public sealed class ReaderListeningModelTests
{
    private static readonly ListeningSessionState Session = new(
        "GEN",
        ChapterNumber: 2,
        VerseNumber: 1,
        VerseText: null,
        new ListeningWordState(ListeningWordTarget.VERSE, 0, 3),
        VerseIndex: 0,
        VerseCount: 2,
        ListeningStatus.PLAYING,
        Progress: 0,
        Elapsed: "0:00",
        Remaining: "2:10",
        Total: "2:10",
        VersionId: "NVI",
        Version: "NVI",
        Day: null,
        LockedChapter: null);

    private static readonly ReaderListeningState Listening = new(true, Session, null, null);

    private readonly Recorder _shared = new();
    private readonly ReaderPageModel _reader;
    private readonly ReaderListeningModel _model;

    public ReaderListeningModelTests()
    {
        _reader = new ReaderPageModel(_shared.SendAsync);
        _reader.UpdateTexts(Recorder.Texts());
        _reader.Update(ReaderPageModelTests.Loaded);
        _model = new ReaderListeningModel(_reader, _shared.SendAsync);
        _model.UpdateTexts(Recorder.Texts());
    }

    private VerseModel First => _reader.Chapters[0].Verses[0];

    private VerseModel Second => _reader.Chapters[0].Verses[1];

    [Fact]
    public void Marks_the_verse_and_the_word_being_read()
    {
        _model.Update(Listening);

        Assert.Equal((First, true), (_model.Verse, First.IsBeingRead));
        Assert.Equal(new PhraseSpanState(0, 3), First.Marks.SpokenWord);
        Assert.Equal("Back to the current verse · Genesis 2:1", _model.BackText);
    }

    [Fact]
    public void Goes_on_to_the_next_verse()
    {
        _model.Update(Listening);

        _model.Update(Listening with { Session = Session with { VerseNumber = Second.Number, Word = null } });

        Assert.Equal((false, null), (First.IsBeingRead, First.Marks.SpokenWord));
        Assert.Equal((Second, true, null), (_model.Verse, Second.IsBeingRead, Second.Marks.SpokenWord));
    }

    [Fact]
    public void Catches_up_with_the_voice_once_it_is_in_view_again()
    {
        _model.Update(Listening);
        _model.Show(false);

        _model.Update(Listening with { Session = Session with { VerseNumber = Second.Number } });
        Assert.Equal(First, _model.Verse);

        _model.Show(true);
        Assert.Equal((Second, false, true), (_model.Verse, First.IsBeingRead, Second.IsBeingRead));
    }

    [Fact]
    public void Marks_only_the_verse_in_another_version_of_the_text()
    {
        _model.Update(Listening);

        _model.Update(Listening with { Session = Session with { VersionId = "KJV" } });

        Assert.Equal((First, true, null), (_model.Verse, First.IsBeingRead, First.Marks.SpokenWord));
    }

    [Theory]
    [InlineData(ListeningWordTarget.HEADING, 0, 3)]
    [InlineData(ListeningWordTarget.VERSE, 0, 5000)]
    public void Marks_no_word_that_is_not_in_the_verse(ListeningWordTarget target, int start, int end)
    {
        _model.Update(Listening with { Session = Session with { Word = new ListeningWordState(target, start, end) } });

        Assert.Equal((true, null), (First.IsBeingRead, First.Marks.SpokenWord));
    }

    [Theory]
    [InlineData(ListeningStatus.FINISHED, 2)]
    [InlineData(ListeningStatus.NEEDS_CONNECTION, 2)]
    [InlineData(ListeningStatus.PLAYING, 3)]
    public void Marks_nothing_when_the_voice_is_not_in_this_text(ListeningStatus status, int chapter)
    {
        _model.Update(Listening);

        _model.Update(Listening with { Session = Session with { Status = status, ChapterNumber = chapter } });

        Assert.Equal((null, false, ""), (_model.Verse, First.IsBeingRead, _model.BackText));
    }

    [Fact]
    public void Says_whether_a_chapter_is_being_listened_to_even_out_of_this_text()
    {
        _model.Update(Listening with { Session = Session with { ChapterNumber = 3 } });
        Assert.Equal((true, null), (_model.IsListening, _model.Verse));

        _model.Update(Listening with { Session = null });

        Assert.False(_model.IsListening);
    }

    [Fact]
    public void Marks_the_verse_again_after_the_text_changed()
    {
        _model.Update(Listening);
        var old = First;

        _reader.Update(ReaderPageModelTests.Loaded with { VersionAbbreviation = "KJV", Chapters = [ReaderPageModelTests.Chapter(1)] });
        _model.Refresh();
        Assert.Null(_model.Verse);

        _reader.Update(ReaderPageModelTests.Loaded);
        _model.Refresh();
        Assert.Equal((First, true), (_model.Verse, First.IsBeingRead));
        Assert.False(old != First && old.IsBeingRead);
    }

    [Fact]
    public async Task Listens_to_the_chapter_in_view_or_opens_its_player()
    {
        _model.Update(Listening with { Session = null });
        Assert.Equal((true, "Listen to the chapter"), (_model.IsAvailable, _model.ListenText));

        await _model.ListenAsync();
        _model.Update(Listening);

        Assert.Equal("Open the player", _model.ListenText);
        Assert.Equal(["""{"type":"listen","bookId":"GEN","chapterNumber":2}"""], _shared.Sent);
    }

    [Fact]
    public async Task Offers_to_mark_the_chapter_that_was_heard()
    {
        _model.Update(Listening with { FinishedChapter = new ChapterLinkState("GEN", 2) });
        Assert.Equal(("Genesis 2 finished", "You heard the whole chapter"), (_model.Finished, _model.FinishedHint));

        await _model.MarkFinishedAsReadAsync();
        await _model.DismissFinishedAsync();
        _model.Update(Listening);

        Assert.Equal(
            ["""{"type":"markHeard","bookId":"GEN","chapterNumber":2}""", """{"type":"dismissFinished"}"""],
            _shared.Sent);
        Assert.Equal("", _model.Finished);
    }

    [Fact]
    public void Says_what_plays_after_the_chapter_that_was_heard()
    {
        _model.Update(Listening with
        {
            FinishedChapter = new ChapterLinkState("GEN", 1),
            PlayingChapter = new ChapterLinkState("GEN", 2),
        });

        Assert.Equal(("Genesis 1 finished", "Playing Genesis 2"), (_model.Finished, _model.FinishedHint));
    }
}
