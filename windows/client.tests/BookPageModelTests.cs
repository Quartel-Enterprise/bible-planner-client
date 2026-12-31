using System.Text.Json;
using BiblePlanner.Client.App;
using BiblePlanner.Client.Books;
using BiblePlanner.Client.Bridge;
using BiblePlanner.Client.Localization;
using Xunit;

namespace BiblePlanner.Client.Tests;

public sealed class BookPageModelTests
{
    private static readonly LoadedBookDetailsState Book = new(
        BookId: "RUT",
        GroupKey: "historical_books",
        Synopsis: "A synopsis",
        Chapters: [new(1, true), new(2, false), new(3, false), new(4, false)],
        Progress: 0.25,
        ReadPercentage: 25,
        ReadChaptersCount: 1,
        AreAllChaptersRead: false,
        IsFavorite: false,
        IsSynopsisExpanded: false,
        IsConfirmingUnmarkAll: false,
        Cover: null,
        AreCoverAnimationsEnabled: false,
        CoverPassages: [],
        IsFinalePlaying: false);

    private readonly List<string> _sent = [];
    private readonly List<string?> _questions = [];
    private readonly BookPageModel _model;

    public BookPageModelTests()
    {
        _model = new BookPageModel(screenEvent =>
        {
            _sent.Add(JsonSerializer.Serialize(screenEvent, BridgeJson.Options));
            return Task.CompletedTask;
        });
        _model.UnmarkQuestionChanged += _questions.Add;
        _model.UpdateTexts(new AppTexts(
            new AppStrings("en"),
            new Dictionary<string, string> { ["RUT"] = "Ruth" },
            new Dictionary<string, string> { ["historical_books"] = "Historical Books" },
            new Dictionary<string, string>(),
            "support@example.com"));
    }

    [Fact]
    public void Shows_nothing_until_the_book_loads()
    {
        _model.Update(new BookDetailsState(null));
        Assert.False(_model.IsLoaded);

        Show(Book);

        Assert.True(_model.IsLoaded);
    }

    [Fact]
    public void Describes_the_book_and_its_chapters()
    {
        Show(Book);

        Assert.Equal(("Ruth", "Historical Books"), (_model.Title, _model.Group));
        Assert.Equal(("1/4 read", "25%", 25), (_model.ReadCount, _model.Percentage, _model.Progress));
        Assert.Equal(["1, Read", "2, Unread", "3, Unread", "4, Unread"], _model.Chapters.Select(chapter => chapter.Name));
        Assert.Equal(("Show more", "Mark all as read"), (_model.SynopsisToggleText, _model.ToggleAllText));
    }

    [Fact]
    public void Offers_the_way_back_of_what_is_expanded_or_read()
    {
        Show(Book with { IsSynopsisExpanded = true, AreAllChaptersRead = true });

        Assert.Equal(("Show less", "Mark all as unread"), (_model.SynopsisToggleText, _model.ToggleAllText));
    }

    [Fact]
    public void Asks_before_unmarking_once_and_tells_when_the_question_closes()
    {
        Show(Book);

        Show(Book with { IsConfirmingUnmarkAll = true });
        Show(Book with { IsConfirmingUnmarkAll = true, IsFavorite = true });
        Show(Book);

        Assert.Equal(["The 4 chapters of Ruth go back to unread.", null], _questions);
    }

    [Fact]
    public void Shows_no_cover_nor_line_while_the_covers_are_off()
    {
        Show(Book);

        Assert.Equal((null, "", false), (_model.Cover, _model.CoverBook, _model.MovesCover));
        Assert.Empty(_model.CoverPassages);
    }

    [Fact]
    public void Shows_the_cover_of_the_book_and_lets_it_go_when_they_are_turned_off()
    {
        Show(Covered("1:1"));

        Assert.Equal((Covered().Cover, "RUT", true), (_model.Cover, _model.CoverBook, _model.MovesCover));
        Assert.Equal("1 of 4 read", _model.CoverCount);

        Show(Book);

        Assert.Equal((null, ""), (_model.Cover, _model.CoverBook));
        Assert.Empty(_model.CoverPassages);
    }

    [Theory]
    [InlineData(1, "0 de 1 lido")]
    [InlineData(4, "0 de 4 lidos")]
    public void Counts_the_chapters_in_the_number_the_language_asks_for(int chapters, string count)
    {
        _model.UpdateTexts(new AppTexts(
            new AppStrings("pt-BR"),
            new Dictionary<string, string>(),
            new Dictionary<string, string>(),
            new Dictionary<string, string>(),
            "support@example.com"));

        Show(Covered() with
        {
            Chapters = [.. Enumerable.Range(1, chapters).Select(number => new ChapterState(number, false))],
            ReadChaptersCount = 0,
        });

        Assert.Equal(count, _model.CoverCount);
    }

    // Invented passages: the real ones give the finales away.
    [Theory]
    [InlineData("Inspired by Ruth 1:1", "1:1")]
    [InlineData("Inspired by Ruth 1:1–3 and 2:4", "1:1–3", "2:4")]
    [InlineData("Inspired by Ruth 1:1, 2:4 and 3:5–6", "1:1", "2:4", "3:5–6")]
    public void Writes_the_passages_in_one_sentence_with_a_link_each(string line, params string[] references)
    {
        Show(Covered(references));

        Assert.Equal(line, string.Concat(_model.CoverPassages.Select(part => part.Text)));
        var links = _model.CoverPassages.Where(part => part.Reference is not null).ToArray();
        Assert.Equal(references, links.Select(link => link.Reference));
        Assert.Equal(references.Select(reference => $"Ruth {reference}"), links.Select(link => link.Name));
    }

    [Fact]
    public void Leaves_the_line_alone_while_it_says_the_same()
    {
        Show(Covered("1:1"));
        var changes = new List<string?>();
        _model.PropertyChanged += (_, change) => changes.Add(change.PropertyName);

        Show(Covered("1:1") with { IsFavorite = true });

        Assert.Contains(nameof(_model.IsFavorite), changes);
        Assert.DoesNotContain(nameof(_model.CoverPassages), changes);
    }

    [Fact]
    public async Task Opens_a_passage_as_the_shared_code_wrote_it()
    {
        await _model.OpenCoverPassageAsync("1:1–3");

        using var sent = JsonDocument.Parse(Assert.Single(_sent));
        Assert.Equal("openCoverPassage", sent.RootElement.GetProperty("type").GetString());
        Assert.Equal("1:1–3", sent.RootElement.GetProperty("reference").GetString());
    }

    [Fact]
    public void Asks_for_the_finale_once_the_cover_has_its_share_and_may_move()
    {
        (double? Share, bool Moves)? asked = null;
        _model.PropertyChanged += (_, change) =>
        {
            if (change.PropertyName == nameof(_model.IsFinalePlaying)) asked = (_model.Cover?.ReadShare, _model.MovesCover);
        };

        Show(Covered() with { Cover = new BookCoverState(1, IsCheckVisible: true, IsFinaleVisible: false), IsFinalePlaying = true });

        Assert.Equal((1, true), asked);
    }

    [Fact]
    public async Task Tells_when_the_finale_ended_and_asks_for_it_again()
    {
        await _model.EndFinaleAsync();
        await _model.ReplayFinaleAsync();

        Assert.Equal(["""{"type":"endFinale"}""", """{"type":"replayFinale"}"""], _sent);
    }

    [Fact]
    public async Task Tells_that_the_finale_cannot_be_drawn_each_time_one_is_asked_for()
    {
        Show(Covered());
        // It failed long before.
        await _model.FollowCoverAsync(hasFailed: true);
        Assert.Empty(_sent);

        foreach (var isPlaying in new[] { true, false, true })
        {
            Show(Covered() with { IsFinalePlaying = isPlaying });
            await _model.FollowCoverAsync(hasFailed: true);
        }

        Assert.Equal(["""{"type":"failCover"}""", """{"type":"failCover"}"""], _sent);
    }

    [Fact]
    public async Task Goes_back_only_once()
    {
        await _model.GoBackAsync();
        await _model.GoBackAsync();

        Assert.Equal(["""{"type":"back"}"""], _sent);
    }

    [Fact]
    public async Task Goes_back_again_after_a_back_that_failed_to_send()
    {
        var attempts = 0;
        var model = new BookPageModel(_ => ++attempts == 1
            ? Task.FromException(new IOException("The bridge is gone"))
            : Task.CompletedTask);

        await Assert.ThrowsAsync<IOException>(model.GoBackAsync);
        await model.GoBackAsync();

        Assert.Equal(2, attempts);
    }

    private static LoadedBookDetailsState Covered(params string[] passages) => Book with
    {
        Cover = new BookCoverState(ReadShare: 0.25, IsCheckVisible: false, IsFinaleVisible: false),
        AreCoverAnimationsEnabled = true,
        CoverPassages = passages,
    };

    private void Show(LoadedBookDetailsState book) => _model.Update(new BookDetailsState(book));
}
