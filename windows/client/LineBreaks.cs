namespace BiblePlanner.Client;

public static class LineBreaks
{
    /// <summary>With the line breaks every app writes, since a text box ends a line with a carriage return alone.</summary>
    public static string Normalize(string text) => text
        .Replace("\r\n", "\n", StringComparison.Ordinal)
        .Replace('\r', '\n');

    /// <summary>On one line, for where there is room for no more: a control that doesn't wrap still breaks at these.</summary>
    public static string Join(string text) => string.Join(' ', text.Split((char[]?)null, StringSplitOptions.RemoveEmptyEntries));
}
