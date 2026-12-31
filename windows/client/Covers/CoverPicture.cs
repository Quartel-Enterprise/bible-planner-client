namespace BiblePlanner.Client.Covers;

/// <summary>What a cover shows now: a segment, repeated or stopped at its first picture, colored up to a share.</summary>
public readonly record struct CoverPicture(CoverSegment Segment, bool IsMoving, double ColoredShare)
{
    // A whole book takes this long to color, and a part of it takes that part.
    private static readonly TimeSpan WholeRise = TimeSpan.FromSeconds(2);

    public bool NeedsGrey => ColoredShare < 1;
    public bool NeedsColors => ColoredShare > 0;

    /// <param name="readShare">The chapters read, from 0 to 1.</param>
    /// <param name="isFinaleVisible">Whether the finale was seen, or the cover would give it away.</param>
    /// <param name="canMove">False with the animations off and where the cover is too small for them.</param>
    public static CoverPicture Of(CoverKind kind, double readShare, bool isFinaleVisible, bool canMove)
    {
        // A series' cover is always in full color.
        var share = kind == CoverKind.SERIES ? 1 : Math.Clamp(readShare, 0, 1);
        var isFinished = isFinaleVisible && kind != CoverKind.SERIES;
        return new CoverPicture(
            isFinished ? CoverSegment.Finished : CoverSegment.Loop(kind),
            canMove && share > 0,
            share);
    }

    public static TimeSpan RiseBetween(double from, double to) => WholeRise * Math.Abs(to - from);

    /// <summary>How fast the loop runs to its end for the finale to start in two seconds at most.</summary>
    public static double RateToFinale(TimeSpan left) => Math.Max(1, left / WholeRise);
}
