namespace BiblePlanner.Client.App;

public enum AppTheme
{
    LIGHT,
    DARK,
    SYSTEM,
}

/// <summary>The app's own, over what Windows' contrast themes give.</summary>
public enum AppContrast
{
    Standard,
    Medium,
    High,
}

public sealed record AppState(
    AppTheme Theme,
    AppContrast Contrast,
    string Locale,
    IReadOnlyDictionary<string, string> BookNames,
    IReadOnlyDictionary<string, string> BookGroupTitles,
    IReadOnlyDictionary<string, string> TestamentTitles,
    string SupportEmail);
