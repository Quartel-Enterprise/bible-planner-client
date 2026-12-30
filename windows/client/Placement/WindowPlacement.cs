namespace BiblePlanner.Client.Placement;

/// <summary>Where the window opens, always whole on one screen.</summary>
public static class WindowPlacement
{
    /// <summary>The smallest side, in the app's units.</summary>
    public const double MinimumSide = 480;
    private const double FirstWidth = 1180;
    private const double FirstHeight = 800;
    // Windows counts in the window an edge nobody sees, at its sides and under it, which one against the end of the
    // screen has out of it.
    private const double UnseenEdge = 8;

    /// <param name="saved">How it was left, null the first time.</param>
    /// <param name="screens">The ones there are now, the first being where a window with no place of its own opens.</param>
    public static PixelRect Open(SavedWindow? saved, IReadOnlyList<Screen> screens)
    {
        if (saved is null) return Center(FirstWidth, FirstHeight, screens[0]);
        var seen = SeenPart(saved);
        var best = screens.MaxBy(screen => screen.WorkArea.SharedArea(seen))!;
        var area = best.WorkArea;
        // Its screen is gone.
        if (area.SharedArea(seen) == 0) return Center(saved.Width, saved.Height, screens[0]);
        var edge = ToPixels(UnseenEdge, best.Scale);
        var width = Math.Min(SideOf(saved.Width, best), area.Width + 2 * edge);
        var height = Math.Min(SideOf(saved.Height, best), area.Height + edge);
        return new PixelRect(
            (int)Math.Clamp(saved.X, area.X - edge, area.Right + edge - width),
            (int)Math.Clamp(saved.Y, area.Y, area.Bottom + edge - height),
            width,
            height);
    }

    private static PixelRect Center(double width, double height, Screen screen) => screen.WorkArea.Center(
        Math.Min(SideOf(width, screen), screen.WorkArea.Width),
        Math.Min(SideOf(height, screen), screen.WorkArea.Height));

    // What was in view, at the scale it had: its unseen edge alone may be over the screen beside its own.
    private static PixelRect SeenPart(SavedWindow saved)
    {
        var edge = ToPixels(UnseenEdge, saved.Scale);
        return new PixelRect(
            saved.X + edge,
            saved.Y,
            ToPixels(saved.Width, saved.Scale) - 2 * edge,
            ToPixels(saved.Height, saved.Scale) - edge);
    }

    private static int SideOf(double units, Screen screen) => ToPixels(Math.Max(units, MinimumSide), screen.Scale);

    private static int ToPixels(double units, double scale) => (int)Math.Round(units * scale);
}
