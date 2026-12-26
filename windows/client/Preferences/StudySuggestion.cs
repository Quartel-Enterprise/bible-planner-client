namespace BiblePlanner.Client.Preferences;

/// <summary>How the app suggests the study of a day that was just read.</summary>
public enum StudySuggestionMode
{
    DIALOG,
    BANNER,
}

/// <summary>Whether it does and how are null while they load.</summary>
public sealed record StudySuggestionState(bool? IsEnabled, StudySuggestionMode? Mode, bool IsSyncOn);

public static class StudySuggestionEvents
{
    public static object SetEnabled(bool isOn) => new { type = "setEnabled", isOn };

    public static object Select(StudySuggestionMode mode) => new { type = "select", mode };
}
