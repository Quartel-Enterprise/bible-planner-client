namespace BiblePlanner.Client.Episodes;

/// <summary>When the animated cover of a series takes the place of its picture.</summary>
internal static class SeriesCover
{
    /// <summary>The book whose cover moves over the picture, or empty where the picture stays as it is.</summary>
    /// <param name="imageUrl">Null for a series without a cover, which has none to move.</param>
    public static string BookOf(string bookId, string? imageUrl, bool areAnimationsEnabled) =>
        areAnimationsEnabled && imageUrl is not null ? bookId : "";
}
