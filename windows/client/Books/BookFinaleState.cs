namespace BiblePlanner.Client.Books;

/// <summary>The sheet of a book just finished. Loaded is null while it loads.</summary>
public sealed record BookFinaleState(LoadedBookFinaleState? Loaded);

/// <param name="InitialReadShare">Where the color rises from: the last chapter is already read here.</param>
/// <param name="IsFinalePlaying">Whether to play the finale, until EndFinale.</param>
/// <param name="AreCoverAnimationsEnabled">The person's switch; the system's own setting is for the app to add.</param>
/// <param name="CoverPassages">Without the book's name ("3:15–17"), the finale's only once it was seen.</param>
public sealed record LoadedBookFinaleState(
    string BookId,
    BookCoverState Cover,
    double InitialReadShare,
    bool IsFinalePlaying,
    bool AreCoverAnimationsEnabled,
    IReadOnlyList<string> CoverPassages);

/// <summary>What the finale's sheet sends the shared code, as the bridge reads it.</summary>
public static class BookFinaleEvents
{
    /// <summary>The drawing ended, or nothing may move. Never for a cover that isn't drawn yet.</summary>
    public static readonly object EndFinale = new { type = "endFinale" };

    /// <summary>The cover's files are there and can't be drawn, so its finale stays unseen for the next visit.</summary>
    public static readonly object FailCover = new { type = "failCover" };

    /// <summary>A press on the cover, which does nothing before the finale was seen.</summary>
    public static readonly object ReplayFinale = new { type = "replayFinale" };

    public static readonly object Continue = new { type = "continue" };

    /// <summary>Every other way to close it.</summary>
    public static readonly object Close = new { type = "close" };
}
