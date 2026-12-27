namespace BiblePlanner.Client.Reader;

/// <summary>The text's sizes, shared by every verse so a change reaches them all.</summary>
public sealed class ReaderStyle : Observable
{
    // As on the other apps, in times the text's size.
    private const double LineSpacing = 1.75;
    private const double NumberScale = 0.65;
    private double _fontSize = 17.5;
    private ReaderFont _font;
    private RulerState? _ruler;

    public double FontSize
    {
        get => _fontSize;
        private set
        {
            if (value == _fontSize) return;
            Set(ref _fontSize, value);
            Notify(nameof(LineHeight));
            Notify(nameof(NumberSize));
        }
    }

    public double LineHeight => FontSize * LineSpacing;

    /// <summary>The size of a verse's number, small beside its text.</summary>
    public double NumberSize => FontSize * NumberScale;

    public ReaderFont Font { get => _font; private set => Set(ref _font, value); }

    /// <summary>Null while the reading ruler is off.</summary>
    public RulerState? Ruler { get => _ruler; private set => Set(ref _ruler, value); }

    internal void Update(ReaderSettingsState settings)
    {
        FontSize = settings.FontSize;
        Font = settings.Font;
        Ruler = settings.Ruler;
    }
}
