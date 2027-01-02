namespace BiblePlanner.Client;

/// <summary>The seconds the last keys skipped: those to one side add up, and one to the other starts over.</summary>
public sealed class SkipRun
{
    private int _seconds;

    /// <summary>"-10" or "+10", as the player shows it.</summary>
    public string Text => _seconds > 0 ? $"+{_seconds}" : $"{_seconds}";

    /// <param name="seconds">Back when negative.</param>
    public void Add(int seconds) => _seconds = Math.Sign(_seconds) == Math.Sign(seconds) ? _seconds + seconds : seconds;

    /// <summary>They stopped, so the next one starts over.</summary>
    public void End() => _seconds = 0;

    /// <summary>Where the left of what shows them goes: centered on the thumb of the position bar, and whole at both ends.</summary>
    /// <param name="fraction">Where the thumb is, from 0 to 1.</param>
    public static double LeftOf(double fraction, double barWidth, double thumbWidth, double width)
    {
        var thumb = thumbWidth / 2 + fraction * (barWidth - thumbWidth);
        return Math.Max(0, Math.Min(thumb - width / 2, barWidth - width));
    }
}
