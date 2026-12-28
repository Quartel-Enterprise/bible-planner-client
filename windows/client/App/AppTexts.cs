using BiblePlanner.Client.Localization;
using BiblePlanner.Client.ReadingPlan;

namespace BiblePlanner.Client.App;

/// <summary>What the screens say in the app's language, as the other apps say it.</summary>
public sealed class AppTexts(
    AppStrings strings,
    IReadOnlyDictionary<string, string> bookNames,
    IReadOnlyDictionary<string, string> bookGroupTitles,
    IReadOnlyDictionary<string, string> testamentTitles,
    string supportEmail)
{
    public AppTexts(AppStrings strings, AppState state)
        : this(strings, state.BookNames, state.BookGroupTitles, state.TestamentTitles, state.SupportEmail)
    {
    }

    public AppStrings Strings { get; } = strings;

    /// <summary>Where a message to support goes.</summary>
    public string SupportEmail { get; } = supportEmail;

    /// <summary>The passages of a day, such as "Genesis 1-3, Psalms 1".</summary>
    public string Reading(IReadOnlyList<PassageState> passages) => string.Join(", ", passages.Select(passage =>
        passage.ChapterRanges is null ? BookName(passage.BookId) : $"{BookName(passage.BookId)} {passage.ChapterRanges}"));

    /// <summary>The Bible's read share, given from 0 to 100, with up to two decimals.</summary>
    public string Percent(double progress)
    {
        var number = progress.ToString("0.##", Strings.Culture);
        // Spanish writes a space before the sign, as the web does.
        return Strings.Culture.TwoLetterISOLanguageName == "es" ? $"{number}\u00A0%" : $"{number}%";
    }

    public string Motivation(MotivationState motivation)
    {
        var name = $"reading_plan_motivation_{motivation.Key}";
        // A key Kotlin adds later falls back to the plan's first message.
        if (Strings.GetOrNull(name) is null) return Strings.Get("reading_plan_motivation_overall_zero");
        return motivation.BookId is null ? Strings.Get(name) : Strings.Get(name, BookName(motivation.BookId));
    }

    /// <summary>A date without its year, like "Jan 5".</summary>
    public string? ShortDate(DateOnly? date) => date?.ToString(
        Strings.Culture.TwoLetterISOLanguageName switch
        {
            "en" => "MMM d",
            "pt" => "d 'de' MMM",
            _ => "d MMM",
        },
        Strings.Culture);

    /// <summary>A language the app or a Bible version is in, by its tag.</summary>
    public string LanguageName(string tag) => tag switch
    {
        "en" => Strings.Get("language_name_english"),
        "pt-BR" => Strings.Get("language_name_portuguese_brazil"),
        "es" => Strings.Get("language_name_spanish"),
        // One the shared code adds later.
        _ => tag,
    };

    /// <summary>A date with its year, like "Jan 5, 2026".</summary>
    public string DateWithYear(DateOnly date) => date.ToString(
        Strings.Culture.TwoLetterISOLanguageName switch
        {
            "en" => "MMM d, yyyy",
            "pt" => "d 'de' MMM 'de' yyyy",
            _ => "d MMM yyyy",
        },
        Strings.Culture);

    public string BookName(string bookId) => bookNames.GetValueOrDefault(bookId, bookId);

    /// <summary>A passage, like "Genesis 1:1-3".</summary>
    public string Reference(string bookId, int chapterNumber, string verseNumbers) =>
        $"{BookName(bookId)} {chapterNumber}:{verseNumbers}";

    /// <summary>A passage's text between quotation marks; nothing for no text.</summary>
    public static string Quoted(string text) => text == "" ? "" : $"“{text}”";

    public string BookGroupTitle(string key) => bookGroupTitles.GetValueOrDefault(key, key);

    public string TestamentTitle(string testament) => testamentTitles.GetValueOrDefault(testament, testament);
}
