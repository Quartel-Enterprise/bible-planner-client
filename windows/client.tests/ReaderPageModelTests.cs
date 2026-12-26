using BiblePlanner.Client.Reader;
using BiblePlanner.Client.Versions;
using Xunit;

namespace BiblePlanner.Client.Tests;

public sealed class ReaderPageModelTests
{
    private static readonly ReaderState Loaded = new(
        BookId: "GEN",
        ChapterNumber: 2,
        IsChapterRead: false,
        Previous: new("GEN", 1),
        Next: new("GEN", 3),
        VersionAbbreviation: "NVI",
        ReaderContent.Loaded,
        Chapters: [Chapter(2)],
        MissingChapter: null,
        new ReaderSettingsState(20, ReaderFont.LORA, IsVerticalReadingEnabled: false),
        IsLoadingPreviousChapter: false,
        IsLoadingNextChapter: false,
        Focus: null);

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

        _model.Update(Loaded with { Chapters = [Chapter(2) with { Verses = [new(1, null, "Another text")] }] });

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

    [Theory]
    [InlineData(DownloadStatus.NotStarted, "Download (4.3 MB)", "")]
    [InlineData(DownloadStatus.Downloading, "", "Downloading 50% · 2.1 MB of 4.3 MB")]
    [InlineData(DownloadStatus.Paused, "Resume download", "Paused 50% · 2.1 MB of 4.3 MB")]
    public void Offers_the_download_of_a_chapter_that_is_not_here(DownloadStatus status, string button, string progress)
    {
        var download = new DownloadState(status, status == DownloadStatus.NotStarted ? 0 : 0.5, "50");

        _model.Update(Loaded with
        {
            Content = ReaderContent.ChapterMissing,
            Chapters = [],
            MissingChapter = new("A version", download, 4_399_999),
        });

        Assert.Equal("You haven't downloaded \"Genesis 2\" in the \"A version\" version yet.", _model.Error);
        Assert.Equal((true, button, progress), (_model.IsMissing, _model.DownloadText, _model.DownloadStatus));
        Assert.Equal((false, false, false), (_model.IsLoaded, _model.HasReadButton, _model.HasLinks));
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

    private static ReaderChapterState Chapter(int number) =>
        new("GEN", number, false, [new(1, "A heading", "A verse"), new(2, null, "Another verse")]);
}
