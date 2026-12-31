namespace BiblePlanner.CoverCheck;

internal readonly record struct Rgb(int R, int G, int B)
{
    private const int Tolerance = 12;

    /// <summary>As the shared code makes the grey copy of a cover.</summary>
    public Rgb Grey
    {
        get
        {
            var luminance = (int)Math.Round(0.2126 * R + 0.7152 * G + 0.0722 * B);
            return new Rgb(luminance, luminance, luminance);
        }
    }

    public bool IsLike(Rgb other) =>
        Math.Abs(R - other.R) <= Tolerance && Math.Abs(G - other.G) <= Tolerance && Math.Abs(B - other.B) <= Tolerance;
}
