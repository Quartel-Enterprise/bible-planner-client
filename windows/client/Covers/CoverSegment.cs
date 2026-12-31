namespace BiblePlanner.Client.Covers;

/// <summary>A part of a cover's animation, from 0 to 1 of the whole file, as the player takes it.</summary>
public readonly record struct CoverSegment(double From, double To, TimeSpan Length)
{
    // The numbers of the files' markers, in frames.
    private const double FramesPerSecond = 30;
    private const double LoopEnd = 240;
    private const double FinaleEnd = 360;
    private const double FileEnd = 600;

    /// <summary>The picture before the finale, moving. A series' file has nothing else.</summary>
    public static CoverSegment Loop(CoverKind kind) => Of(0, LoopEnd, kind == CoverKind.SERIES ? LoopEnd : FileEnd);

    public static CoverSegment Finale { get; } = Of(LoopEnd, FinaleEnd, FileEnd);

    /// <summary>The picture with what the finale brought, moving.</summary>
    public static CoverSegment Finished { get; } = Of(FinaleEnd, FileEnd, FileEnd);

    /// <summary>Where the segment is after repeating for that long.</summary>
    public double At(TimeSpan elapsed) => From + (To - From) * (elapsed / Length % 1);

    private static CoverSegment Of(double start, double end, double fileEnd) =>
        new(start / fileEnd, end / fileEnd, TimeSpan.FromSeconds((end - start) / FramesPerSecond));
}
