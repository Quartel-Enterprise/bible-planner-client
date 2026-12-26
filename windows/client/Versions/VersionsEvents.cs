namespace BiblePlanner.Client.Versions;

/// <summary>What the Bible versions send the shared code, as the bridge reads it.</summary>
public static class VersionsEvents
{
    public static readonly object OpenFilters = new { type = "openFilters" };
    public static readonly object DismissFilters = new { type = "dismissFilters" };
    public static readonly object ClearFilters = new { type = "clearFilters" };
    public static readonly object Retry = new { type = "retry" };
    public static readonly object Back = new { type = "back" };

    public static object Select(string id) => new { type = "select", id };

    public static object Download(string id) => new { type = "download", id };

    public static object Pause(string id) => new { type = "pause", id };

    public static object Resume(string id) => new { type = "resume", id };

    public static object Update(string id) => new { type = "update", id };

    public static object Delete(string id) => new { type = "delete", id };

    public static object Search(string query) => new { type = "search", query };

    public static object SelectSuggestion(string id) => new { type = "selectSuggestion", id };

    /// <param name="language">Null for the filter of the downloaded versions.</param>
    public static object ToggleFilter(string? language) => new { type = "toggleFilter", language };
}

public static class PendingUpdatesEvents
{
    public static readonly object Update = new { type = "update" };
    public static readonly object Dismiss = new { type = "dismiss" };

    public static object Toggle(string id) => new { type = "toggle", id };
}
