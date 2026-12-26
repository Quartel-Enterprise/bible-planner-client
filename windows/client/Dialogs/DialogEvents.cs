namespace BiblePlanner.Client.Dialogs;

/// <summary>What happens once in a dialog, named by its type.</summary>
public sealed record DialogAction(string Type)
{
    public const string Error = "error";
}

public static class DialogEvents
{
    public static readonly object Confirm = new { type = "confirm" };
    public static readonly object Cancel = new { type = "cancel" };

    public static object SaveStartDate(DateOnly date) => new { type = "save", date };
}
