using System.Globalization;

namespace BiblePlanner.Client.Books;

/// <summary>The part of a book's name the search matched, with a length of 0 when it matched none.</summary>
public readonly record struct NameMatch(int Start, int Length)
{
    /// <summary>Ignores case and accents, as the shared code does, so "Genese" finds "Gênese".</summary>
    public static NameMatch Find(string name, string query)
    {
        if (string.IsNullOrWhiteSpace(query)) return default;
        var start = CultureInfo.InvariantCulture.CompareInfo.IndexOf(
            name,
            query,
            CompareOptions.IgnoreCase | CompareOptions.IgnoreNonSpace,
            out var length);
        return start < 0 ? default : new NameMatch(start, length);
    }
}
