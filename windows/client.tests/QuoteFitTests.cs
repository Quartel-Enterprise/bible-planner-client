using BiblePlanner.Client.Verses;
using Xunit;

namespace BiblePlanner.Client.Tests;

public sealed class QuoteFitTests
{
    private const double Width = 190;

    [Fact]
    public void Writes_a_short_passage_in_the_largest_size() =>
        Assert.Equal((16, "Jesus wept."), QuoteFit.In(200, "Jesus wept.", LinesOf));

    [Fact]
    public void Writes_a_longer_one_in_the_largest_size_it_fits()
    {
        var passage = Words(60);

        var (size, text) = QuoteFit.In(200, passage, LinesOf);

        Assert.InRange(size, 7.5, 15.5);
        Assert.Equal(passage, text);
        Assert.True(LinesOf(text, size) * size * QuoteFit.LineHeight <= 200);
        Assert.True(LinesOf(text, size + 0.5) * (size + 0.5) * QuoteFit.LineHeight > 200);
    }

    [Fact]
    public void Cuts_one_too_long_for_the_smallest_size_between_words()
    {
        var passage = Words(900);

        var (size, text) = QuoteFit.In(200, passage, LinesOf);

        Assert.Equal(7, size);
        Assert.EndsWith("word…", text);
        Assert.StartsWith(text[..^1], passage);
        Assert.True(LinesOf(text, size) * size * QuoteFit.LineHeight <= 200);
        Assert.True(LinesOf(text[..^1] + " word…", size) * size * QuoteFit.LineHeight > 200);
    }

    [Fact]
    public void Says_a_passage_goes_on_when_it_is_cut_at_the_end_of_a_verse() =>
        Assert.Equal((7, "First.…"), QuoteFit.In(12, "First.\nSecond.", (text, _) => text.Split('\n').Length));

    [Fact]
    public void Leaves_a_passage_of_one_word_whole() =>
        Assert.Equal((7, "Word"), QuoteFit.In(1, "Word", (_, _) => 1));

    private static string Words(int count) => string.Join(' ', Enumerable.Repeat("word", count));

    // Letters half as wide as the text is tall.
    private static int LinesOf(string text, double size) => (int)Math.Ceiling(text.Length * size / 2 / Width);
}
