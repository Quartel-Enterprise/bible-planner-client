namespace BiblePlanner.Client.Verses;

/// <summary>What the panel of the selected verses sends the shared code, as the bridge reads it.</summary>
public static class VerseSelectionEvents
{
    public static readonly object Close = new { type = "close" };
    public static readonly object SelectWholeVerses = new { type = "selectWholeVerses" };
    public static readonly object ToggleSaved = new { type = "toggleSaved" };
    public static readonly object OpenNote = new { type = "openNote" };
    public static readonly object Share = new { type = "share" };
    public static readonly object Copy = new { type = "copy" };

    public static object Highlight(string colorKey) => new { type = "highlight", colorKey };
}

public static class VerseNoteEvents
{
    public static readonly object Save = new { type = "save" };
    public static readonly object Delete = new { type = "delete" };
    public static readonly object ConfirmDelete = new { type = "confirmDelete" };
    public static readonly object CancelDelete = new { type = "cancelDelete" };
    public static readonly object Dismiss = new { type = "dismiss" };

    public static object ChangeText(string text) => new { type = "changeText", text };
}

public static class ShareVerseEvents
{
    public static readonly object ShareText = new { type = "shareText" };
    public static readonly object ShareImage = new { type = "shareImage" };
    public static readonly object Dismiss = new { type = "dismiss" };
}
