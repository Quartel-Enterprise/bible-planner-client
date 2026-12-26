using BiblePlanner.Client.App;

namespace BiblePlanner.Client.Books;

/// <summary>A passage the search leads to: its name over its text, or what stands for it.</summary>
public sealed record PassageItem(string Title, string Detail, bool IsRead, string OpenName)
{
    internal static PassageItem Create(BookPassageState passage, AppTexts texts)
    {
        var strings = texts.Strings;
        var detail = passage.TextStatus switch
        {
            PassageTextStatus.WholeChapter =>
                strings.Get("books_search_passage_chapter", passage.ChapterNumber, passage.ChapterCount),
            PassageTextStatus.Loading => strings.Get("windows_loading"),
            PassageTextStatus.Unavailable => strings.Get("books_search_passage_no_version"),
            _ => passage.VerseText ?? "",
        };
        string[] parts = [passage.Title, detail, passage.IsChapterRead ? strings.Get("books_chapter_read") : ""];
        return new PassageItem(
            passage.Title,
            detail,
            passage.IsChapterRead,
            string.Join(", ", parts.Where(part => part != "")));
    }
}
