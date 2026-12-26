using BiblePlanner.Client.Verses;
using Xunit;

namespace BiblePlanner.Client.Tests;

public sealed class VerseSelectionModelTests
{
    private static readonly HighlightColorState Teal = new("teal", null, null, null);
    private static readonly HighlightColorState Yellow = new("yellow", null, null, null);
    private static readonly VerseSelectionState State = new(
        BookId: "GEN",
        ChapterNumber: 1,
        VerseNumbers: "1-3",
        VerseCount: 3,
        Presets: [Teal, Yellow],
        CustomColors: [new("c:200:60", 200, 80, 60)],
        ActiveColorKey: null,
        IsSaved: false,
        HasNote: false,
        PhraseQuote: null);

    private readonly Recorder _shared = new();
    private readonly VerseSelectionModel _model;

    public VerseSelectionModelTests()
    {
        _model = new VerseSelectionModel(_shared.SendAsync);
        _model.UpdateTexts(Recorder.Texts());
    }

    [Fact]
    public void Names_the_verses_and_what_can_be_done_with_them()
    {
        _model.Update(State);

        Assert.Equal(("Genesis 1:1-3", ""), (_model.Title, _model.Phrase));
        Assert.Equal(("Save", "Note"), (_model.SaveText, _model.NoteText));
        Assert.Equal(["Teal", "Yellow", "Custom color 1"], _model.Colors.Select(color => color.SpokenName));
    }

    [Fact]
    public void Tells_what_the_verses_already_have()
    {
        _model.Update(State);
        var yellow = _model.Colors[1];

        _model.Update(State with { ActiveColorKey = "yellow", IsSaved = true, HasNote = true });

        Assert.Same(yellow, _model.Colors[1]);
        Assert.Equal((true, "Yellow, Selected"), (yellow.IsActive, yellow.SpokenName));
        Assert.Equal(("Saved", "View note"), (_model.SaveText, _model.NoteText));
    }

    [Fact]
    public void Quotes_a_phrase_and_offers_its_whole_verses()
    {
        _model.Update(State with { PhraseQuote = "Let there be light", VerseCount = 1 });

        Assert.Equal(("“Let there be light”", "Whole verse"), (_model.Phrase, _model.WholeVersesText));
    }

    [Fact]
    public void Leaves_out_a_color_it_does_not_know()
    {
        _model.Update(State with { Presets = [Teal, new("later", null, null, null)], CustomColors = [] });

        Assert.Equal(["teal"], _model.Colors.Select(color => color.Key));
    }

    [Fact]
    public async Task Sends_the_color_that_was_picked()
    {
        _model.Update(State);

        await _model.HighlightAsync(_model.Colors[2]);

        Assert.Equal(["""{"type":"highlight","colorKey":"c:200:60"}"""], _shared.Sent);
    }

    [Theory]
    [InlineData(0, 100, 50, 255, 0, 0)]
    [InlineData(240, 100, 50, 0, 0, 255)]
    [InlineData(200, 80, 60, 71, 180, 235)]
    [InlineData(90, 0, 60, 153, 153, 153)]
    public void Mixes_a_custom_color(int hue, int saturation, int lightness, byte red, byte green, byte blue) =>
        Assert.Equal(
            new HighlightColor(red, green, blue, 0.35),
            HighlightColor.From(new HighlightColorState("c", hue, saturation, lightness)));
}
