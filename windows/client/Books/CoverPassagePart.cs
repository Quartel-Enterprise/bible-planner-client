using BiblePlanner.Client.App;

namespace BiblePlanner.Client.Books;

/// <summary>A piece of the line that says which passages inspired the cover: words, or a passage to open.</summary>
/// <param name="Reference">The passage as the shared code takes it back, null for words.</param>
/// <param name="Name">What a screen reader says for the passage, with its book.</param>
public sealed record CoverPassagePart(string Text, string? Reference = null, string Name = "")
{
    // The texts go up to it, more than any cover has.
    private const int MostPassages = 3;

    /// <summary>The whole line, empty without passages.</summary>
    /// <param name="passages">Without the book's name, as the shared code writes them.</param>
    internal static IReadOnlyList<CoverPassagePart> LineOf(string bookId, IReadOnlyList<string> passages, AppTexts texts)
    {
        var references = passages.Take(MostPassages).ToArray();
        if (references.Length == 0) return [];
        var names = references.Select(reference => $"{texts.BookName(bookId)} {reference}").ToArray();
        // Only the first one says the book.
        return
        [
            .. texts.Strings
                .GetPieces($"windows_cover_passages_{references.Length}", [names[0], .. references[1..]])
                .Select(piece => piece.Argument is { } index
                    ? new CoverPassagePart(piece.Text, references[index], names[index])
                    : new CoverPassagePart(piece.Text)),
        ];
    }
}
