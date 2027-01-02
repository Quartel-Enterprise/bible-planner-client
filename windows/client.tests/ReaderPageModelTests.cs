using BiblePlanner.Client.Connection;
using BiblePlanner.Client.Reader;
using BiblePlanner.Client.Verses;
using BiblePlanner.Client.Versions;
using Xunit;

namespace BiblePlanner.Client.Tests;

public sealed class ReaderPageModelTests
{
    internal static readonly ReaderState Loaded = new(
        BookId: "GEN",
        ChapterNumber: 2,
        IsChapterRead: false,
        Previous: new("GEN", 1),
        Next: new("GEN", 3),
        VersionAbbreviation: "NVI",
        ReaderContent.Loaded,
        Chapters: [Chapter(2)],
        MissingChapter: null,
        new ReaderSettingsState(20, ReaderFont.LORA, IsVerticalReadingEnabled: false, IsNoteIconEnabled: true, Ruler: null),
        IsLoadingPreviousChapter: false,
        IsLoadingNextChapter: false,
        IsOpeningStudy: false,
        Focus: null,
        CompletedDay: null);

    private static readonly ReaderState Vertical = Loaded with
    {
        Settings = Loaded.Settings with { IsVerticalReadingEnabled = true },
    };

    private readonly Recorder _shared = new();
    private readonly ReaderPageModel _model;

    public ReaderPageModelTests()
    {
        _model = new ReaderPageModel(_shared.SendAsync);
        _model.UpdateTexts(Recorder.Texts());
    }

    [Fact]
    public void Shows_a_chapter_and_names_the_ones_around_it()
    {
        _model.Update(Loaded);

        Assert.Equal((true, false, "Genesis 2"), (_model.IsLoaded, _model.IsLoading, _model.Title));
        Assert.Equal(("Genesis 1", "Genesis 3", true), (_model.Previous, _model.Next, _model.HasLinks));
        Assert.Equal((true, "Mark as Read", "NVI"), (_model.HasReadButton, _model.ReadText, _model.Version));
        var chapter = Assert.Single(_model.Chapters);
        Assert.Equal(("GENESIS", "2", false), (chapter.Book, chapter.Number, chapter.HasReadButton));
        Assert.Equal(["A heading", ""], chapter.Verses.Select(verse => verse.Heading));
    }

    [Fact]
    public async Task Opens_the_study_of_the_chapter_being_read_once()
    {
        _model.Update(Loaded);
        await _model.OpenStudyAsync();
        await _model.OpenStudyAsync(_model.Chapters[0]);
        _model.Update(Loaded with { IsOpeningStudy = true });
        await _model.OpenStudyAsync();

        Assert.Equal(
            [
                """{"type":"openStudy","bookId":"GEN","chapterNumber":2,"source":"TOP_BAR"}""",
                """{"type":"openStudy","bookId":"GEN","chapterNumber":2,"source":"CHAPTER_END"}""",
            ],
            _shared.Sent);
        Assert.Equal(("Study this chapter", true), (_model.Chapters[0].StudyText, _model.Chapters[0].IsOpeningStudy));
    }

    [Fact]
    public void Says_how_many_studies_are_left_for_free_only_for_a_chapter_that_takes_one()
    {
        _model.Update(Loaded with { Chapters = [Chapter(2) with { FreeStudiesLeft = 2 }] });

        Assert.Equal("Study this chapter, 2 free", _model.StudyName);
        var chapter = _model.Chapters[0];
        Assert.Equal(("Study this chapter", "2 free", "Study this chapter, 2 free"), (chapter.StudyText, chapter.FreeStudies, chapter.StudyName));

        _model.Update(Loaded);

        Assert.Equal("Study this chapter", _model.StudyName);
        Assert.Equal(("", "Study this chapter"), (chapter.FreeStudies, chapter.StudyName));
    }

    [Fact]
    public async Task Says_in_the_bar_what_is_left_for_the_chapter_at_the_top_of_the_text()
    {
        _model.Update(Vertical with { Chapters = [Chapter(2), Chapter(3) with { FreeStudiesLeft = 1 }] });
        Assert.Equal("Study this chapter", _model.StudyName);

        await _model.ShowChapterAsync(_model.Chapters[1]);

        Assert.Equal("Study this chapter, 1 free", _model.StudyName);
    }

    [Theory]
    [InlineData(false, false, false, VersePick.ONLY)]
    [InlineData(false, true, false, VersePick.TOGGLE)]
    [InlineData(false, false, true, VersePick.RANGE)]
    [InlineData(false, true, true, VersePick.RANGE)]
    [InlineData(true, false, false, null)]
    [InlineData(true, true, true, null)]
    public void Picks_verses_by_the_keys_held_except_with_a_finger(bool isTouch, bool isControlHeld, bool isShiftHeld, VersePick? pick) =>
        Assert.Equal(pick, ReaderPageModel.PickOf(isTouch, isControlHeld, isShiftHeld));

    [Fact]
    public void Ends_with_no_chapter_past_the_last_one()
    {
        _model.Update(Loaded with { Next = null });

        Assert.Equal("", _model.Next);
    }

    [Fact]
    public void Keeps_the_text_on_screen_when_only_its_read_mark_changes()
    {
        _model.Update(Loaded);
        var verses = _model.Chapters[0].Verses;

        _model.Update(Loaded with { IsChapterRead = true, Chapters = [Chapter(2) with { IsRead = true }] });

        Assert.Same(verses, _model.Chapters[0].Verses);
        Assert.Equal((true, "Read"), (_model.IsRead, _model.Chapters[0].ReadText));
    }

    [Fact]
    public void Draws_another_text_when_the_version_changes()
    {
        _model.Update(Loaded);

        _model.Update(Loaded with { Chapters = [Chapter(2) with { Verses = [Verse(1, null, "Another text")] }] });

        Assert.Equal("Another text", Assert.Single(_model.Chapters[0].Verses).Text);
    }

    [Fact]
    public void Gives_each_chapter_its_own_read_button_while_reading_vertically()
    {
        _model.Update(Vertical with { Chapters = [Chapter(2), Chapter(3)] });

        Assert.Equal((false, false), (_model.HasReadButton, _model.HasLinks));
        Assert.All(_model.Chapters, chapter => Assert.True(chapter.HasReadButton));
    }

    [Fact]
    public async Task Follows_the_chapter_at_the_top_of_the_text()
    {
        _model.Update(Vertical with { Chapters = [Chapter(2), Chapter(3)] });

        await _model.ShowChapterAsync(_model.Chapters[1]);
        await _model.ShowChapterAsync(_model.Chapters[1]);
        _model.Update(Vertical with { Chapters = [Chapter(2), Chapter(3), Chapter(4)] });

        Assert.Equal("Genesis 3", _model.Title);
        Assert.Equal(["""{"type":"showChapter","bookId":"GEN","chapterNumber":3}"""], _shared.Sent);
    }

    [Fact]
    public async Task Asks_for_the_next_chapter_once_until_it_arrives()
    {
        _model.Update(Vertical);
        await _model.ReachEndAsync();
        await _model.ReachEndAsync();
        Assert.Single(_shared.Sent);

        _model.Update(Vertical with { Chapters = [Chapter(2), Chapter(3)] });
        await _model.ReachEndAsync();

        Assert.Equal(["""{"type":"reachEnd"}""", """{"type":"reachEnd"}"""], _shared.Sent);
    }

    [Fact]
    public async Task Grows_again_after_vertical_reading_was_turned_off_and_on()
    {
        _model.Update(Vertical);
        await _model.ReachStartAsync();
        await _model.ReachEndAsync();
        _model.Update(Loaded);
        _model.Update(Vertical);
        _shared.Sent.Clear();

        await _model.ReachStartAsync();
        await _model.ReachEndAsync();

        Assert.Equal(["""{"type":"reachStart"}""", """{"type":"reachEnd"}"""], _shared.Sent);
    }

    [Fact]
    public async Task Asks_for_no_other_chapter_while_reading_one_at_a_time()
    {
        _model.Update(Loaded);

        await _model.ReachStartAsync();
        await _model.ReachEndAsync();

        Assert.Empty(_shared.Sent);
    }

    [Fact]
    public async Task Marks_the_chapter_of_the_button_that_was_clicked()
    {
        _model.Update(Vertical with { Chapters = [Chapter(2), Chapter(3)] });

        await _model.ToggleReadAsync(_model.Chapters[1]);
        await _model.ToggleReadAsync();

        Assert.Equal(
            [
                """{"type":"toggleRead","bookId":"GEN","chapterNumber":3}""",
                """{"type":"toggleRead","bookId":"GEN","chapterNumber":2}""",
            ],
            _shared.Sent);
    }

    [Fact]
    public void Paints_the_highlights_without_drawing_the_text_again()
    {
        _model.Update(Loaded);
        var verses = _model.Chapters[0].Verses;
        var yellow = new HighlightColorState("yellow", null, null, null);
        var custom = new HighlightColorState("c:120:50", 120, 100, 50);
        var unknown = new HighlightColorState("later", null, null, null);

        _model.Update(Loaded with
        {
            Chapters =
            [
                new("GEN", 2, "nvi", false, null,
                [
                    Verse(1, "A heading", "A verse") with
                    {
                        IsSelected = true,
                        Highlight = yellow,
                        HighlightRanges = [new(2, 7, custom), new(0, 1, unknown)],
                    },
                    Verse(2, null, "Another verse") with { SelectedPhrase = new(0, 7) },
                ]),
            ],
        });

        Assert.Same(verses[0], _model.Chapters[0].Verses[0]);
        var marks = verses[0].Marks;
        Assert.Equal([(0, 7), (2, 7)], marks.Ranges.Select(range => (range.Start, range.End)));
        Assert.Equal(new HighlightColor(0, 255, 0, 0.35), marks.Ranges[1].Color);
        Assert.True(marks.IsSelected);
        Assert.Equal("1, Selected", verses[0].Name);
        Assert.Equal(new PhraseSpanState(0, 7), verses[1].Marks.Phrase);
    }

    [Fact]
    public void Shows_the_icon_of_a_note_while_the_setting_is_on()
    {
        ReaderChapterState[] chapters = [new("GEN", 2, "nvi", false, null, [Verse(1, null, "A verse") with { NoteIcon = NoteIcon.Text }])];
        _model.Update(Loaded with { Chapters = chapters });
        var verse = _model.Chapters[0].Verses[0];
        Assert.Equal((NoteIcon.Text, "Open note, 1"), (verse.NoteIcon, verse.NoteName));

        _model.Update(Loaded with { Chapters = chapters, Settings = Loaded.Settings with { IsNoteIconEnabled = false } });

        Assert.Equal((NoteIcon.None, ""), (verse.NoteIcon, verse.NoteName));
    }

    [Theory]
    [InlineData(DownloadStatus.NotStarted, "You haven't downloaded \"Genesis 2\" in the \"A version\" version yet.", "Download (4.3 MB)", "")]
    [InlineData(
        DownloadStatus.Downloading,
        "Downloading \"A version\" so you can read it here, even offline.",
        "",
        "Downloading 50% · 2.1 MB of 4.3 MB")]
    [InlineData(
        DownloadStatus.Paused,
        "\"A version\" hasn't finished downloading yet. Resume the download to read here, or choose another version.",
        "Resume download",
        "Paused 50% · 2.1 MB of 4.3 MB")]
    public void Offers_the_download_of_a_chapter_that_is_not_here(DownloadStatus status, string error, string button, string progress)
    {
        var download = new DownloadState(status, status == DownloadStatus.NotStarted ? 0 : 0.5, "50");

        _model.Update(Loaded with
        {
            Content = ReaderContent.ChapterMissing,
            Chapters = [],
            MissingChapter = new("A version", download, 4_399_999, IsStalled: false, Problem: null, CanReadDownloaded: false, IsResumedWhenFixed: false),
        });

        Assert.Equal(error, _model.Error);
        Assert.Equal((true, button, progress), (_model.IsMissing, _model.DownloadText, _model.DownloadStatus));
        Assert.Equal((false, false, false), (_model.IsLoaded, _model.HasReadButton, _model.HasLinks));
    }

    [Fact]
    public void Offers_a_way_out_of_a_download_that_goes_nowhere()
    {
        _model.Update(Loaded with
        {
            Content = ReaderContent.ChapterMissing,
            Chapters = [],
            MissingChapter = new("A version", new DownloadState(DownloadStatus.Downloading, 0.5, "50"), 4_399_999, IsStalled: true, Problem: null, CanReadDownloaded: false, IsResumedWhenFixed: false),
        });

        Assert.Equal(
            "The download of \"A version\" stopped. Check your connection and try again, or choose another version.",
            _model.Error);
        Assert.Equal((true, "Try again", ""), (_model.IsMissing, _model.DownloadText, _model.DownloadStatus));
    }

    [Fact]
    public void Offers_to_load_the_versions_again_when_there_are_none()
    {
        _model.Update(Loaded with
        {
            Content = ReaderContent.ChapterMissing,
            Chapters = [],
            MissingChapter = new("", new DownloadState(DownloadStatus.NotStarted, 0, "0"), null, IsStalled: false, Problem: null, CanReadDownloaded: false, IsResumedWhenFixed: false),
        });

        Assert.Equal("Couldn't load the Bible versions. Check your connection and try again.", _model.Error);
        Assert.Equal((true, "Try again", ""), (_model.IsMissing, _model.DownloadText, _model.DownloadStatus));
    }

    [Fact]
    public void Says_why_the_connection_kept_the_chapter_from_downloading()
    {
        _model.Update(Missing(new(ConnectionCause.Offline), isResumedWhenFixed: true));

        var failure = _model.Connection!;
        Assert.Equal(
            ("You're offline", "This chapter isn't downloaded yet. Connect to go on."),
            (failure.Title, failure.Message));
        Assert.Equal((true, false, "What's going on"), (failure.RetriesByItself, failure.IsCostly, failure.ExplainText));
        Assert.Equal(("", false, "", ""), (_model.Error, _model.IsMissing, _model.DownloadText, _model.DownloadStatus));

        _model.Update(Loaded);

        Assert.Null(_model.Connection);
    }

    [Fact]
    public void Says_the_chapter_can_be_downloaded_once_the_server_is_back()
    {
        _model.Update(Missing(new(ConnectionCause.Server)));

        Assert.Equal(
            "This chapter isn't downloaded yet. It isn't your internet. You can download and read it once the server is back.",
            _model.Connection!.Message);
    }

    [Fact]
    public void Promises_no_retry_of_a_download_nobody_asked_for()
    {
        _model.Update(Missing(new(ConnectionCause.Offline), isResumedWhenFixed: false));

        Assert.Equal((false, ""), (_model.Connection!.RetriesByItself, _model.Connection.AutoRetryText));
    }

    [Theory]
    [InlineData(ConnectionCause.Offline)]
    [InlineData(null)]
    public void Offers_to_read_a_downloaded_version_instead(ConnectionCause? cause)
    {
        _model.Update(Missing(new(cause), canReadDownloaded: true));

        Assert.Equal(
            ("Read in a downloaded version", ""),
            (_model.Connection!.ReadDownloadedText, _model.Connection.ExplainText));
    }

    [Fact]
    public void Asks_to_free_space_when_the_chapter_does_not_fit()
    {
        _model.Update(Missing(new(null), isResumedWhenFixed: true));

        Assert.Equal((FailureButton.FreeSpace, "This PC is out of space"), (_model.Connection!.Button, _model.Connection.Title));
        Assert.Equal((false, ""), (_model.IsMissing, _model.Error));
    }

    [Fact]
    public void Tells_the_chapter_failure_instead_of_an_unknown_error()
    {
        _model.Update(Missing(new(ConnectionCause.Offline)) with { Content = ReaderContent.Failed });

        Assert.Equal("", _model.Error);
        Assert.NotNull(_model.Connection);
    }

    [Fact]
    public async Task Sends_what_the_failure_of_a_chapter_asks_for()
    {
        await _model.ReadDownloadedAsync();
        await _model.ResumeDownloadAsync();

        Assert.Equal(["""{"type":"readDownloaded"}""", """{"type":"connectionFixed"}"""], _shared.Sent);
    }

    [Fact]
    public void Says_what_went_wrong_and_forgets_it_once_the_text_loads()
    {
        _model.Update(Loaded with { Content = ReaderContent.Failed, Chapters = [] });
        Assert.Equal(("An unknown error occurred.", false), (_model.Error, _model.IsMissing));

        _model.Update(Loaded);

        Assert.Equal("", _model.Error);
    }

    [Fact]
    public void Sizes_the_text_from_one_setting()
    {
        var changes = new List<string?>();
        _model.Style.PropertyChanged += (_, change) => changes.Add(change.PropertyName);

        _model.Update(Loaded);

        Assert.Equal((20, 35, 13), (_model.Style.FontSize, _model.Style.LineHeight, _model.Style.NumberSize));
        Assert.Equal(["FontSize", "LineHeight", "NumberSize"], changes);
    }

    [Fact]
    public void Has_verses_to_scroll_to_only_once_the_text_is_there()
    {
        var focus = new VerseFocusState("GEN", 2, [2]);
        _model.Update(Loaded with { Content = ReaderContent.Loading, Chapters = [], Focus = focus });
        Assert.Null(_model.Focus);

        _model.Update(Loaded with { Focus = focus });

        Assert.Equal(focus, _model.Focus);
    }

    internal static ReaderChapterState Chapter(int number) =>
        new("GEN", number, "nvi", false, null, [Verse(1, "A heading", "A verse"), Verse(2, null, "Another verse")]);

    private static ReaderState Missing(
        ChapterProblemState problem,
        bool canReadDownloaded = false,
        bool isResumedWhenFixed = false) => Loaded with
    {
        Content = ReaderContent.ChapterMissing,
        Chapters = [],
        MissingChapter = new(
            "A version",
            new DownloadState(DownloadStatus.Paused, 0.5, "50"),
            4_399_999,
            IsStalled: true,
            problem,
            canReadDownloaded,
            isResumedWhenFixed),
    };

    private static VerseState Verse(int number, string? heading, string text) =>
        new(number, heading, text, IsSelected: false, null, [], null, NoteIcon.None);
}
