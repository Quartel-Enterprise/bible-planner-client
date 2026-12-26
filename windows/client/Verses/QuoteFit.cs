namespace BiblePlanner.Client.Verses;

/// <summary>Writes a passage on the card as large as it fits, and as much of it as fits in the smallest size.</summary>
public static class QuoteFit
{
    /// <summary>Times the size, how tall a line is.</summary>
    public const double LineHeight = 1.62;

    // The sizes of the other apps, for a card 242 wide.
    private const double MaxSize = 16;
    private const double MinSize = 7;
    private const double Step = 0.5;

    /// <param name="linesOf">How many lines a text takes in a size.</param>
    public static (double Size, string Text) In(double height, string text, Func<string, double, int> linesOf)
    {
        for (var size = MaxSize; size >= MinSize; size -= Step)
        {
            if (linesOf(text, size) * size * LineHeight <= height) return (size, text);
        }
        var lines = Math.Max(1, (int)(height / (MinSize * LineHeight)));
        // The longest start that fits, cut between words: the text's own cut says nothing at the end of a verse.
        var ends = Enumerable.Range(0, text.Length).Where(index => char.IsWhiteSpace(text[index])).ToArray();
        string Cut(int end) => text[..end].TrimEnd() + "…";
        var (fitting, tooLong) = (-1, ends.Length);
        while (tooLong - fitting > 1)
        {
            var middle = (fitting + tooLong) / 2;
            if (linesOf(Cut(ends[middle]), MinSize) <= lines) fitting = middle;
            else tooLong = middle;
        }
        return (MinSize, fitting < 0 ? text : Cut(ends[fitting]));
    }
}
