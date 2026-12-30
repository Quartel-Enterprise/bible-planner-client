using BiblePlanner.Client.Account;

namespace BiblePlanner.Client.ReleaseNotes;

public enum ReleaseNotesContent
{
    Loading,
    Loaded,

    /// <summary>Nothing came out after the first version on Windows.</summary>
    FirstVersion,
    /// <summary>The versions after the first one changed nothing on Windows.</summary>
    Empty,
    Failed,
}

public enum ReleaseNotesTab
{
    PAST_VERSIONS,
    LATEST,
    UPCOMING,
}

public enum ReleaseType
{
    LATEST,
    UPCOMING,
    PAST,
}

/// <param name="Date">Null for a version whose day isn't known.</param>
/// <param name="HasPage">Whether GitHub has a page of it.</param>
public sealed record ReleaseState(
    string Version,
    ReleaseType Type,
    RelativeTimeState? Date,
    bool HasPage,
    IReadOnlyList<string> Changes);

/// <param name="Tab">Null until they are loaded.</param>
/// <param name="Releases">The ones of the tab.</param>
public sealed record ReleaseNotesState(
    ReleaseNotesContent Content,
    IReadOnlyList<ReleaseNotesTab> Tabs,
    ReleaseNotesTab? Tab,
    IReadOnlyList<ReleaseState> Releases);

public static class ReleaseNotesEvents
{
    public static readonly object OpenAll = new { type = "openAll" };
    public static readonly object Back = new { type = "back" };

    public static object SelectTab(ReleaseNotesTab tab) => new { type = "selectTab", tab };

    public static object OpenRelease(string version) => new { type = "openRelease", version };
}
