namespace BiblePlanner.App.Dialogs;

/// <summary>Between a day and what the date controls take, at noon so no time zone's clock change moves the day.</summary>
internal static class DateValues
{
    private static readonly TimeOnly Noon = new(12, 0);

    public static DateTimeOffset ToControl(this DateOnly date) => new(date.ToDateTime(Noon));

    public static DateOnly ToDate(this DateTimeOffset value) => DateOnly.FromDateTime(value.LocalDateTime);
}
