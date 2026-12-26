namespace BiblePlanner.Client.Days;

/// <summary>What the day's screen sends the shared code, as the bridge reads it.</summary>
public static class DayEvents
{
    public static readonly object ToggleDayRead = new { type = "toggleDayRead" };
    public static readonly object EditDate = new { type = "editDate" };
    public static readonly object DismissDate = new { type = "dismissDate" };
    public static readonly object FocusNotes = new { type = "focusNotes" };
    public static readonly object ClearNotes = new { type = "clearNotes" };
    public static readonly object AskAi = new { type = "askAi" };
    public static readonly object Back = new { type = "back" };

    public static object TogglePassageRead(int index) => new { type = "togglePassageRead", index };

    public static object OpenPassage(int index) => new { type = "openPassage", index };

    public static object SaveDate(DateOnly date, TimeOnly time) =>
        new { type = "saveDate", date, hour = time.Hour, minute = time.Minute };

    public static object ChangeNotes(string notes) => new { type = "changeNotes", notes };
}
