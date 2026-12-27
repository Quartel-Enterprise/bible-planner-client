using BiblePlanner.Client.Localization;

namespace BiblePlanner.Client.Verses;

public enum ColorCodeError
{
    NOT_A_CODE,
    RGB_OUT_OF_RANGE,
}

/// <summary>A hue from 0 to 360, and the others from 0 to 100.</summary>
public readonly record struct PickedColor(int Hue, int Saturation, int Lightness)
{
    public HighlightColor Color => HighlightColor.FromHsl(Hue, Saturation / 100.0, Lightness / 100.0);
}

/// <param name="LowestLightness">The text stays legible over the ones from it to the highest.</param>
/// <param name="Code">As it was typed.</param>
public sealed record ColorPickerState(
    int Hue,
    int Saturation,
    int Lightness,
    int LowestLightness,
    int HighestLightness,
    string Code,
    ColorCodeError? CodeError,
    bool CanApply);

/// <summary>A color being made: by its sliders or by its code, each of which moves the other.</summary>
public sealed class ColorPickerModel(Func<object, Task> send) : Observable
{
    private readonly Echoed<PickedColor> _echoedColor = new(default);
    private readonly EchoedText _echoedCode = new();
    private ColorPickerState? _state;
    private bool _isOpen;
    private bool _canApply;
    private string _code = "";
    private string _error = "";
    private PickedColor _color;

    public bool IsOpen { get => _isOpen; private set => Set(ref _isOpen, value); }
    public PickedColor Color { get => _color; private set => Set(ref _color, value); }
    public string Code { get => _code; private set => Set(ref _code, value); }

    /// <summary>What is wrong with the code, empty for nothing.</summary>
    public string Error { get => _error; private set => Set(ref _error, value); }

    public bool CanApply { get => _canApply; private set => Set(ref _canApply, value); }

    public int LowestLightness => _state?.LowestLightness ?? 0;

    public int HighestLightness => _state?.HighestLightness ?? 100;

    public Task ChangeColorAsync(PickedColor color)
    {
        if (!_echoedColor.Change(color)) return Task.CompletedTask;
        Color = color;
        return send(VerseSelectionEvents.ChangeColor(color));
    }

    public Task ChangeCodeAsync(string code)
    {
        if (!_echoedCode.Change(code)) return Task.CompletedTask;
        Code = code;
        return send(VerseSelectionEvents.ChangeCode(code));
    }

    public Task ApplyAsync() => CanApply ? send(VerseSelectionEvents.ApplyColor) : Task.CompletedTask;

    public Task CancelAsync() => send(VerseSelectionEvents.CancelPicker);

    internal void Update(ColorPickerState? state, AppStrings strings)
    {
        _state = state;
        if (state is null)
        {
            _echoedColor.Reset();
            _echoedCode.Reset();
            IsOpen = false;
            return;
        }
        _echoedColor.Sync(new PickedColor(state.Hue, state.Saturation, state.Lightness));
        _echoedCode.Sync(state.Code);
        (Color, Code) = (_echoedColor.Value, _echoedCode.Text);
        Error = state.CodeError switch
        {
            ColorCodeError.NOT_A_CODE => strings.Get("verse_selection_color_code_error"),
            ColorCodeError.RGB_OUT_OF_RANGE => strings.Get("verse_selection_color_rgb_error"),
            _ => "",
        };
        CanApply = state.CanApply;
        IsOpen = true;
    }
}
