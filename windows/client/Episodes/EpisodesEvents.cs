using BiblePlanner.Client.Books;

namespace BiblePlanner.Client.Episodes;

/// <summary>What the Episodes screen sends the shared code, as the bridge reads it.</summary>
public static class EpisodesEvents
{
    public static readonly object SubmitSearch = new { type = "submitSearch" };
    public static readonly object Continue = new { type = "continue" };
    public static readonly object ContinueWithPro = new { type = "continueWithPro" };
    public static readonly object Retry = new { type = "retry" };
    public static readonly object OpenFilters = new { type = "openFilters" };
    public static readonly object DismissFilters = new { type = "dismissFilters" };
    public static readonly object OpenSort = new { type = "openSort" };
    public static readonly object DismissSort = new { type = "dismissSort" };

    public static object Search(string query) => new { type = "search", query };

    public static object SelectSuggestion(string bookId) => new { type = "selectSuggestion", bookId };

    public static object OpenEpisode(string bookId, int episodeNumber) => new { type = "openEpisode", bookId, episodeNumber };

    public static object OpenSeries(string bookId) => new { type = "openSeries", bookId };

    public static object ToggleFilter(EpisodeFilter filter) => new { type = "toggleFilter", filter };

    public static object SelectSortOrder(NameSortOrder sortOrder) => new { type = "selectSortOrder", sortOrder };
}

/// <summary>What a series' page sends the shared code.</summary>
public static class SeriesEvents
{
    public static readonly object Continue = new { type = "continue" };
    public static readonly object Retry = new { type = "retry" };
    public static readonly object Back = new { type = "back" };

    public static object OpenEpisode(int episodeNumber) => new { type = "openEpisode", episodeNumber };

    public static object SetFinished(int episodeNumber, bool isFinished) =>
        new { type = "setFinished", episodeNumber, isFinished };

    public static object Download(int episodeNumber) => new { type = "download", episodeNumber };

    public static object CancelDownload(int episodeNumber) => new { type = "cancelDownload", episodeNumber };

    public static object DeleteDownload(int episodeNumber) => new { type = "deleteDownload", episodeNumber };

    /// <summary>The list of them opened, which is the page's to do.</summary>
    public static readonly object OpenDownloads = new { type = "openDownloads" };
    public static readonly object DeleteAllDownloads = new { type = "deleteAllDownloads" };

    /// <summary>One of the list of them, of any series.</summary>
    public static object DeleteListedDownload(string bookId, int episodeNumber, string language) =>
        new { type = "deleteListedDownload", bookId, episodeNumber, language };

    public static object Celebrated(int episodeCount) => new { type = "celebrated", episodeCount };
}

/// <summary>What the series of a book's page sends the shared code.</summary>
public static class BookSeriesEvents
{
    public static readonly object Open = new { type = "open" };
    public static readonly object Continue = new { type = "continue" };
}

/// <summary>What the bar of the episode playing sends the shared code.</summary>
public static class EpisodeBarEvents
{
    public static readonly object Open = new { type = "open" };
    public static readonly object PlayPause = new { type = "playPause" };
    public static readonly object Close = new { type = "close" };
}
