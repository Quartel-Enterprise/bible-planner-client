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
        LockedColorKeys: [],
        CustomColors: [new("c:200:60", 200, 80, 60)],
        CanCreateColors: true,
        Picker: null,
        ActiveColorKey: null,
        IsSaved: false,
        HasNote: false,
        PhraseQuote: null);

    private static readonly ColorPickerState Picker = new(265, 80, 62, 30, 85, "#A370EC", null, CanApply: true);

    private readonly Recorder _shared = new();
    private readonly VerseSelectionModel _model;

    public VerseSelectionModelTests()
    {
        _model = new VerseSelectionModel(_shared.SendAsync);
        _model.UpdateTexts(Recorder.Texts());
    }

    [Fact]
    public async Task Leads_a_free_user_to_the_paywall()
    {
        _model.Update(State with { LockedColorKeys = ["yellow"], CustomColors = [], CanCreateColors = false });
        Assert.Equal(["Teal", "Yellow, Pro only"], _model.Colors.Select(color => color.SpokenName));
        Assert.Equal((true, "Custom color, Pro only", ""), (_model.IsPickerLocked, _model.PickerName, _model.Hint));

        await _model.HighlightAsync(_model.Colors[1]);
        await _model.RemoveAsync(_model.Colors[0]);
        Assert.Equal(["""{"type":"openLockedColor"}"""], _shared.Sent);

        _model.Update(State);
        Assert.Equal((false, "Yellow"), (_model.Colors[1].IsLocked, _model.Colors[1].SpokenName));
        Assert.Equal("Custom color", _model.PickerName);
    }

    [Fact]
    public async Task Removes_only_the_colors_the_person_made()
    {
        _model.Update(State);
        foreach (var color in _model.Colors) await _model.RemoveAsync(color);

        Assert.Equal(["""{"type":"removeColor","colorKey":"c:200:60"}"""], _shared.Sent);
        Assert.Equal("Right-click a custom color to remove it from the palette", _model.Hint);
    }

    [Fact]
    public async Task Makes_a_color_by_its_sliders_or_its_code()
    {
        var picker = _model.Picker;
        _model.Update(State with { Picker = Picker });
        Assert.Equal((true, new PickedColor(265, 80, 62), "#A370EC"), (picker.IsOpen, picker.Color, picker.Code));
        Assert.Equal((30, 85), (picker.LowestLightness, picker.HighestLightness));

        // A drag tells every point, and the answer to an older one doesn't take the slider back.
        await picker.ChangeColorAsync(new PickedColor(200, 80, 62));
        await picker.ChangeColorAsync(new PickedColor(210, 80, 62));
        _model.Update(State with { Picker = Picker with { Hue = 200, Code = "#70BAEC" } });
        Assert.Equal((new PickedColor(210, 80, 62), "#70BAEC"), (picker.Color, picker.Code));
        _model.Update(State with { Picker = Picker with { Hue = 210, Code = "#70AEEC" } });

        await picker.ChangeCodeAsync("#12");
        _model.Update(State with { Picker = Picker with { Hue = 210, Code = "#12", CanApply = false } });
        await picker.ApplyAsync();
        Assert.Equal(("#12", "", false), (picker.Code, picker.Error, picker.CanApply));
        await picker.ChangeCodeAsync("#3A7BD5");
        _model.Update(State with { Picker = Picker with { Hue = 215, Saturation = 65, Lightness = 53, Code = "#3A7BD5" } });
        await picker.ApplyAsync();
        Assert.Equal(new PickedColor(215, 65, 53), picker.Color);

        Assert.Equal(
            [
                """{"type":"changeColor","hue":200,"saturation":80,"lightness":62}""",
                """{"type":"changeColor","hue":210,"saturation":80,"lightness":62}""",
                """{"type":"changeCode","code":"#12"}""",
                """{"type":"changeCode","code":"#3A7BD5"}""",
                """{"type":"applyColor"}""",
            ],
            _shared.Sent);
    }

    [Fact]
    public async Task Starts_over_when_the_picker_opens_again()
    {
        _model.Update(State with { Picker = Picker });
        await _model.Picker.ChangeCodeAsync("nonsense");
        _model.Update(State with { Picker = Picker with { Code = "nonsense", CodeError = ColorCodeError.NOT_A_CODE, CanApply = false } });
        Assert.Equal("Type a code like #3A7BD5", _model.Picker.Error);

        _model.Update(State);
        Assert.False(_model.Picker.IsOpen);
        _model.Update(State with { Picker = Picker });

        Assert.Equal((true, "#A370EC", "", true), (_model.Picker.IsOpen, _model.Picker.Code, _model.Picker.Error, _model.Picker.CanApply));
    }

    [Theory]
    [InlineData("en")]
    [InlineData("pt-BR")]
    [InlineData("es")]
    public void Has_the_texts_of_the_colors_in_every_language(string locale)
    {
        var strings = Recorder.Texts(locale).Strings;

        Assert.NotEqual(
            new DeleteColorAction("deleted", KeptHighlights: true).ToNotice(strings),
            new DeleteColorAction("deleted", KeptHighlights: false).ToNotice(strings));
        foreach (var name in new[] { "windows_color_hue", "windows_color_saturation", "windows_color_lightness", "delete_highlight_color_title", "verse_selection_color_rgb_error" })
            Assert.NotEqual("", strings.Get(name));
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
