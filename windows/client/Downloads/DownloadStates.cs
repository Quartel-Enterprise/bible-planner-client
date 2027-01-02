namespace BiblePlanner.Client.Downloads;

/// <param name="Progress">Of all the downloads under way together, from 0 to 1; null with none.</param>
public sealed record DownloadsState(float? Progress);

/// <summary>What happens once to a download.</summary>
/// <param name="Id">The name of its notification.</param>
/// <param name="Name">The Bible version's, null for an episode.</param>
/// <param name="BookId">The episode's book, null for a Bible version.</param>
public sealed record DownloadsAction(
    string Type,
    string? Id = null,
    string? Name = null,
    string? BookId = null,
    int Episode = 0,
    bool IsSuccess = false)
{
    public const string VersionEnded = "versionEnded";
    public const string EpisodeEnded = "episodeEnded";

    /// <summary>What was told of one no longer holds.</summary>
    public const string Dismiss = "dismiss";
    public const string DismissEpisodes = "dismissEpisodes";
}

public static class DownloadsEvents
{
    /// <summary>The notification of a download was clicked.</summary>
    public static object Open(DownloadLink link) => link.BookId is { } book
        ? new { type = "openSeries", bookId = book }
        : new { type = "openVersions", isSuccess = link.IsSuccess };
}
