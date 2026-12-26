namespace BiblePlanner.Client.Annotations;

/// <summary>What the list of annotations sends the shared code, as the bridge reads it.</summary>
public static class AnnotationsEvents
{
    public static readonly object Back = new { type = "back" };
    public static readonly object OpenBooks = new { type = "openBooks" };
    public static readonly object OpenPeriods = new { type = "openPeriods" };
    public static readonly object DismissMenu = new { type = "dismissMenu" };
    public static readonly object DismissRange = new { type = "dismissRange" };
    public static readonly object ClearFilters = new { type = "clearFilters" };
    public static readonly object DismissItemMenu = new { type = "dismissItemMenu" };
    public static readonly object ConfirmRemoval = new { type = "confirmRemoval" };
    public static readonly object CancelRemoval = new { type = "cancelRemoval" };

    public static object Search(string query) => new { type = "search", query };

    public static object SelectType(AnnotationTypeFilter filter) => new { type = "selectType", filter };

    public static object SelectColor(string colorKey) => new { type = "selectColor", colorKey };

    public static object SelectBook(string? bookId) => new { type = "selectBook", bookId };

    public static object SelectPeriod(AnnotationPeriod period) => new { type = "selectPeriod", period };

    public static object ApplyRange(DateOnly start, DateOnly? end) => new { type = "applyRange", start, end };

    public static object Open(string key) => new { type = "open", key };

    public static object OpenItemMenu(string key) => new { type = "openItemMenu", key };

    public static object OpenInChapter(string key) => new { type = "openInChapter", key };

    public static object OpenNote(string key) => new { type = "openNote", key };

    public static object Share(string key) => new { type = "share", key };

    public static object Remove(string key) => new { type = "remove", key };

    public static object UseVersion(string id) => new { type = "useVersion", id };
}
