using Xunit;

namespace BiblePlanner.Client.Tests;

/// <summary>The Microsoft Store's listing (windows/store-listing) keeps within what the Partner Center takes.</summary>
public class StoreListingTests
{
    private const int Screens = 8;

    /// <summary>The languages the images are captured in.</summary>
    public static TheoryData<string> Languages =>
    [
        .. File.ReadLines(Path.Combine(AppContext.BaseDirectory, "store-listing", "locales.tsv"))
            .Where(line => line.Length > 0 && !line.StartsWith('#'))
            .Select(line => line.Split('\t')[0]),
    ];

    [Theory]
    [MemberData(nameof(Languages))]
    public void The_texts_fit_their_fields(string language)
    {
        Assert.InRange(Read(language, "description").Length, 1, 10_000);
        // What the Store shows before "more".
        Assert.InRange(Read(language, "short_description").Length, 1, 270);
    }

    [Theory]
    [MemberData(nameof(Languages))]
    public void The_description_has_no_address(string language) =>
        Assert.DoesNotContain("http", Read(language, "description"), StringComparison.OrdinalIgnoreCase);

    [Theory]
    [MemberData(nameof(Languages))]
    public void The_lists_fit_their_fields(string language)
    {
        AssertList(language, "features", most: 20, longest: 200);
        AssertList(language, "search_terms", most: 7, longest: 30);
        // The Partner Center takes no more than 21 words across all the search terms.
        var words = ReadLines(language, "search_terms").Sum(term => term.Split(' ', StringSplitOptions.RemoveEmptyEntries).Length);
        Assert.InRange(words, 1, 21);
    }

    [Theory]
    [MemberData(nameof(Languages))]
    public void Every_screen_has_its_caption(string language)
    {
        AssertList(language, "captions", most: Screens, longest: 200);
        Assert.Equal(Screens, ReadLines(language, "captions").Length);
    }

    private static void AssertList(string language, string field, int most, int longest)
    {
        var lines = ReadLines(language, field);
        Assert.InRange(lines.Length, 1, most);
        Assert.All(lines, line => Assert.InRange(line.Trim().Length, 1, longest));
        Assert.Equal(lines.Distinct(), lines);
    }

    private static string[] ReadLines(string language, string field) => Read(language, field).Split('\n');

    private static string Read(string language, string field) =>
        File.ReadAllText(Path.Combine(AppContext.BaseDirectory, "store-listing", language, $"{field}.txt")).ReplaceLineEndings("\n").Trim();
}
