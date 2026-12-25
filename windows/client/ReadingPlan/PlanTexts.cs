using BiblePlanner.Client.Localization;

namespace BiblePlanner.Client.ReadingPlan;

/// <summary>What the Plans screen says, as the other apps say it.</summary>
public sealed class PlanTexts(AppStrings strings, IReadOnlyDictionary<string, string> bookNames)
{
    public AppStrings Strings { get; } = strings;

    /// <summary>The passages of a day, such as "Genesis 1-3, Psalms 1".</summary>
    public string Reading(IReadOnlyList<PassageState> passages) => string.Join(", ", passages.Select(passage =>
        passage.ChapterRanges is null ? BookName(passage.BookId) : $"{BookName(passage.BookId)} {passage.ChapterRanges}"));

    /// <summary>The Bible's read share, given from 0 to 100, with up to two decimals.</summary>
    public string Percent(double progress)
    {
        var number = Math.Round(progress, 2).ToString("0.##", Strings.Culture);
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

    private string BookName(string bookId) => bookNames.GetValueOrDefault(bookId, bookId);
}
