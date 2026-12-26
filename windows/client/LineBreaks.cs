namespace BiblePlanner.Client;

public static class LineBreaks
{
    /// <summary>With the line breaks every app writes, since a text box ends a line with a carriage return alone.</summary>
    public static string Normalize(string text) => text
        .Replace("\r\n", "\n", StringComparison.Ordinal)
        .Replace('\r', '\n');
}
