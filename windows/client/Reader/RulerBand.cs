namespace BiblePlanner.Client.Reader;

/// <summary>Where the reading ruler's band is over the text, which it never leaves nor goes under its own buttons.</summary>
public sealed class RulerBand
{
    // As on the other apps: room around the lines, and where it starts.
    private const double ExtraHeight = 14;
    private const double Start = 24;
    private double _top = Start;
    private double _textHeight;
    private double _reserved;

    public double Height { get; private set; }

    public double Top => Math.Clamp(_top, 0, Math.Max(0, _textHeight - _reserved - Height));

    /// <param name="lineHeight">Of the text, as it is on screen.</param>
    /// <param name="textHeight">How much of the window the text has.</param>
    /// <param name="reserved">How much of its end the ruler's buttons take.</param>
    public void Measure(int lines, double lineHeight, double textHeight, double reserved)
    {
        Height = lines * lineHeight + ExtraHeight;
        (_textHeight, _reserved) = (textHeight, reserved);
    }

    /// <summary>Under the pointer, unless it is on its way to the buttons.</summary>
    public void Follow(double pointer)
    {
        if (pointer >= 0 && pointer <= _textHeight - _reserved) _top = pointer - Height / 2;
    }

    /// <summary>From where it is seen, so a move past an end leaves nothing to come back from.</summary>
    public void Move(double distance)
    {
        _top = Top + distance;
        _top = Top;
    }

    /// <summary>At the start of the text again, for a ruler turned on again.</summary>
    public void Reset() => _top = Start;
}
