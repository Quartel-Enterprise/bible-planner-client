namespace BiblePlanner.Client.Covers;

/// <summary>The files of the cover asked for, as Lottie text.</summary>
/// <param name="Book">Whose they are, null until one is asked for.</param>
/// <param name="Colored">Null while there is no such cover.</param>
/// <param name="Grey">The same drawing without its colors. A series' cover has none.</param>
public sealed record CoverState(string? Book, CoverKind? Kind, string? Colored, string? Grey);

public static class CoverEvents
{
    public static object Show(string book, CoverKind kind) => new { type = "show", book, kind };
}
