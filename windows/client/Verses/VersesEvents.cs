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

    /// <summary>Leads to the paywall.</summary>
    public static readonly object OpenLockedColor = new { type = "openLockedColor" };

    public static readonly object OpenPicker = new { type = "openPicker" };
    public static readonly object ApplyColor = new { type = "applyColor" };
    public static readonly object CancelPicker = new { type = "cancelPicker" };

    public static object Highlight(string colorKey) => new { type = "highlight", colorKey };

    public static object ChangeColor(PickedColor color) =>
        new { type = "changeColor", hue = color.Hue, saturation = color.Saturation, lightness = color.Lightness };

    public static object ChangeCode(string code) => new { type = "changeCode", code };

    /// <summary>Asks first, in a dialog of its own.</summary>
    public static object RemoveColor(string colorKey) => new { type = "removeColor", colorKey };
}

public static class DeleteColorEvents
{
    public static readonly object Cancel = new { type = "cancel" };

    public static object Delete(bool keepsHighlights) => new { type = "delete", keepsHighlights };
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
