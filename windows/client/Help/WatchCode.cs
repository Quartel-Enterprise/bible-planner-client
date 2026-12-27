namespace BiblePlanner.Client.Help;

/// <summary>
/// Reads the code a watch shows from what is typed or pasted. The shared code's rule (WatchCode.kt), with the same tests:
/// the field shows the code before the bridge could answer with it.
/// </summary>
public static class WatchCode
{
    private const int Length = 6;

    /// <summary>The code alone: the watch shows it with a space, and it may be typed in lowercase.</summary>
    /// <param name="previous">The code that was there. A whole one pasted after it takes its place.</param>
    public static string Read(string text, string previous)
    {
        var added = Clean(text.StartsWith(previous, StringComparison.Ordinal) ? text[previous.Length..] : text);
        return added.Length == Length ? added : Clean(text);
    }

    private static string Clean(string text) =>
        string.Concat(text.Where(char.IsAsciiLetterOrDigit).Take(Length)).ToUpperInvariant();
}
