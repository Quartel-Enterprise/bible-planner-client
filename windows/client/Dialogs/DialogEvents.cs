namespace BiblePlanner.Client.Dialogs;

public static class DialogEvents
{
    public static readonly object Confirm = new { type = "confirm" };
    public static readonly object Cancel = new { type = "cancel" };

    public static object SaveStartDate(DateOnly date) => new { type = "save", date };
}
