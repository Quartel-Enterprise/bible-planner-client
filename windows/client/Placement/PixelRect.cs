namespace BiblePlanner.Client.Placement;

/// <summary>A place on the desktop, in physical pixels, where a screen left of or above the main one is negative.</summary>
public sealed record PixelRect(int X, int Y, int Width, int Height)
{
    // Wider than an int, which a place read from a file may be the end of.
    public long Right => (long)X + Width;

    public long Bottom => (long)Y + Height;

    public bool Contains(double x, double y) => x >= X && x < Right && y >= Y && y < Bottom;

    /// <summary>How much of the two is in the same place.</summary>
    public double SharedArea(PixelRect other)
    {
        double width = Math.Min(Right, other.Right) - Math.Max(X, other.X);
        double height = Math.Min(Bottom, other.Bottom) - Math.Max(Y, other.Y);
        return Math.Max(0, width) * Math.Max(0, height);
    }

    /// <summary>The middle of this one, for something of that size.</summary>
    public PixelRect Center(int width, int height) => new(X + (Width - width) / 2, Y + (Height - height) / 2, width, height);
}
