using BiblePlanner.Client.Books;
using BiblePlanner.Client.Localization;

namespace BiblePlanner.Client.Search;

/// <summary>What a search of books says about itself, in each screen that has one.</summary>
internal static class SearchTexts
{
    /// <summary>Which name's results are shown when nothing matched what was typed; empty otherwise.</summary>
    public static string CorrectionOf(SearchCorrectionState? correction, AppStrings strings) =>
        correction is null ? "" : strings.Get("search_showing", correction.ShownName, correction.TypedQuery);

    /// <summary>That the chapter or verse searched doesn't exist; empty otherwise.</summary>
    public static string NoticeOf(ReferenceNoticeState? notice, AppStrings strings) => notice switch
    {
        null => "",
        { VerseNumber: { } verse } => strings.Get(
            "search_verse_not_found",
            notice.BookName,
            notice.ChapterNumber,
            notice.Count,
            verse),
        _ => strings.Get("search_chapter_not_found", notice.BookName, notice.Count, notice.ChapterNumber),
    };
}
