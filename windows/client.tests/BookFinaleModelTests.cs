using System.Text.Json;
using BiblePlanner.Client.App;
using BiblePlanner.Client.Books;
using BiblePlanner.Client.Bridge;
using BiblePlanner.Client.Localization;
using Xunit;

namespace BiblePlanner.Client.Tests;

public sealed class BookFinaleModelTests
{
    private static readonly LoadedBookFinaleState Playing = new(
        BookId: "RUT",
        Cover: new BookCoverState(ReadShare: 1, IsCheckVisible: true, IsFinaleVisible: false),
        InitialReadShare: 0.75,
        IsFinalePlaying: true,
        AreCoverAnimationsEnabled: true,
        CoverPassages: ["1:1"]);

    private static readonly LoadedBookFinaleState Seen = Playing with
    {
        Cover = new BookCoverState(ReadShare: 1, IsCheckVisible: true, IsFinaleVisible: true),
        IsFinalePlaying = false,
        CoverPassages = ["1:1", "2:4"],
    };

    private readonly List<string> _sent = [];
    private readonly BookFinaleModel _model;

    public BookFinaleModelTests() => _model = new BookFinaleModel(TextsIn("en"), screenEvent =>
    {
        _sent.Add(JsonSerializer.Serialize(screenEvent, BridgeJson.Options));
        return Task.CompletedTask;
    });

    [Fact]
    public void Says_nothing_until_the_book_loads()
    {
        _model.Update(new BookFinaleState(null));

        Assert.Equal((false, "", "", ""), (_model.IsLoaded, _model.Title, _model.Passages, _model.Book));
    }

    [Theory]
    [InlineData("en", "You finished Ruth")]
    [InlineData("pt-BR", "Você terminou Ruth")]
    [InlineData("es", "Terminaste Ruth")]
    public void Names_the_book_in_the_language_of_the_app(string language, string title)
    {
        var model = new BookFinaleModel(TextsIn(language), _ => Task.CompletedTask);

        model.Update(new BookFinaleState(Playing));

        Assert.Equal(title, model.Title);
    }

    [Fact]
    public void Tells_what_the_finale_brings_only_once_it_was_seen()
    {
        Show(Playing);
        Assert.Equal(("Inspired by Ruth 1:1", false), (_model.Passages, _model.IsFinaleVisible));

        Show(Seen);
        Assert.Equal(("Inspired by Ruth 1:1 and 2:4", true), (_model.Passages, _model.IsFinaleVisible));
    }

    [Fact]
    public void Starts_the_color_where_the_last_chapter_found_it()
    {
        Show(Playing);

        Assert.Equal(0.75, _model.ReadShare(isDrawn: false, moves: true));
        Assert.Equal(1, _model.ReadShare(isDrawn: true, moves: true));
    }

    [Fact]
    public void Starts_in_full_color_where_no_rise_is_seen()
    {
        Show(Playing);
        Assert.Equal(1, _model.ReadShare(isDrawn: false, moves: false));

        Show(Seen);
        Assert.Equal(1, _model.ReadShare(isDrawn: false, moves: true));
    }

    [Fact]
    public async Task Sends_each_answer_as_its_own()
    {
        await _model.EndFinaleAsync();
        await _model.ReplayFinaleAsync();
        await _model.ContinueAsync();
        await _model.CloseAsync();

        Assert.Equal(
            ["""{"type":"endFinale"}""", """{"type":"replayFinale"}""", """{"type":"continue"}""", """{"type":"close"}"""],
            _sent);
    }

    [Fact]
    public async Task Tells_once_that_the_finale_cannot_be_drawn_and_only_when_the_cover_failed()
    {
        Show(Playing);
        await _model.FollowCoverAsync(hasFailed: false);
        Assert.Empty(_sent);

        await _model.FollowCoverAsync(hasFailed: true);
        await _model.FollowCoverAsync(hasFailed: true);

        Assert.Equal(["""{"type":"failCover"}"""], _sent);
    }

    private static AppTexts TextsIn(string language) => new(
        new AppStrings(language),
        new Dictionary<string, string> { ["RUT"] = "Ruth" },
        new Dictionary<string, string>(),
        new Dictionary<string, string>(),
        "support@example.com");

    private void Show(LoadedBookFinaleState finale) => _model.Update(new BookFinaleState(finale));
}
