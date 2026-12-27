using BiblePlanner.Client.App;

namespace BiblePlanner.Client.Preferences;

/// <param name="Theme">Null while it loads.</param>
/// <param name="IsSyncOn">Whether the choice goes with the account to the other devices, which takes one.</param>
public sealed record ThemeState(AppTheme? Theme, IReadOnlyList<AppTheme> Themes, AppContrast Contrast, bool IsSyncOn);

/// <summary>The languages go by their tag, like "pt-BR".</summary>
public sealed record LanguageState(string Locale, IReadOnlyList<string> Locales, bool IsSyncOn);

public static class PreferenceEvents
{
    public static readonly object Dismiss = new { type = "dismiss" };

    public static object SelectTheme(AppTheme theme) => new { type = "select", theme };

    public static object SelectContrast(AppContrast contrast) => new { type = "selectContrast", contrast };

    public static object SelectLanguage(string locale) => new { type = "select", locale };

    public static object SetSync(bool isOn) => new { type = "setSync", isOn };
}
