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

    private void Show(LoadedBookDetailsState book) => _model.Update(new BookDetailsState(book));
}
