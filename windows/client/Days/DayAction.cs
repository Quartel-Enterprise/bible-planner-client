namespace BiblePlanner.Client.Days;

/// <summary>What happens once on the day's screen. Key names a message, and Text is one the shared code wrote.</summary>
public sealed record DayAction(string Type, string? Key = null, string? Text = null);
