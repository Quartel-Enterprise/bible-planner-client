namespace BiblePlanner.Client.App;

public enum AppTheme
{
    LIGHT,
    DARK,
    SYSTEM,
}

public sealed record AppState(
    AppTheme Theme,
    string Locale,
    IReadOnlyDictionary<string, string> BookNames,
    IReadOnlyDictionary<string, string> BookGroupTitles,
    IReadOnlyDictionary<string, string> TestamentTitles);
