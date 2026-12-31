namespace BiblePlanner.Client.Covers;

/// <summary>The sizes of the wide cover at the top of a book's page, as docs/cover-format.md of the media repository has them.</summary>
public static class CoverHeader
{
    /// <summary>A page this wide has the cover as a card, and a narrower one from edge to edge.</summary>
    public const double WideFrom = 600;

    /// <summary>What is around the page's content, and between the card and what is beside it.</summary>
    public const double Margin = 24;

    private const double WidestCard = 400;
    // Of what there is to scroll until only the bar is left. Apart, so a small move doesn't fold and unfold it.
    private const double FoldsAt = 0.74;
    private const double UnfoldsAt = 0.66;

    public static double FullHeight(double width) => width * 3 / 4;

    public static double CardWidth(double pageWidth) => Math.Min(WidestCard, (pageWidth - 3 * Margin) / 2);

    public static double CardHeight(double cardWidth) => cardWidth * 9 / 16;

    /// <summary>Whether it is a thumbnail in the bar, after the page scrolled that far.</summary>
    /// <param name="range">How far the page scrolls until only the bar is left of the cover.</param>
    public static bool IsFolded(bool wasFolded, double offset, double range) =>
        range > 0 && offset > range * (wasFolded ? UnfoldsAt : FoldsAt);
}
