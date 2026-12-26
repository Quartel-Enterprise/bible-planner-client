namespace BiblePlanner.Client.ReadingPlan;

/// <summary>What the Plans screen sends the shared code, as the bridge reads it.</summary>
public static class ReadingPlanEvents
{
    public static readonly object ToggleUpcoming = new { type = "toggleUpcoming" };
    public static readonly object ToggleCompleted = new { type = "toggleCompleted" };
    public static readonly object SkipToToday = new { type = "skipToToday" };
    public static readonly object ScrollToWeekCompleted = new { type = "scrollToWeekCompleted" };
    public static readonly object FlashCompleted = new { type = "flashCompleted" };
    public static readonly object OpenOptions = new { type = "openOptions" };
    public static readonly object DismissOptions = new { type = "dismissOptions" };
    public static readonly object EditStartDate = new { type = "editStartDate" };
    public static readonly object DeleteProgress = new { type = "deleteProgress" };

    public static object SelectPlan(ReadingPlanType plan) => new { type = "selectPlan", plan };

    public static object ToggleWeek(int weekNumber) => new { type = "toggleWeek", weekNumber };

    /// <summary>Opens the reader on the first chapter of the day still unread.</summary>
    public static object ResumeReading(int weekNumber, int dayNumber) =>
        new { type = "resumeReading", weekNumber, dayNumber };

    public static object OpenDay(int weekNumber, int dayNumber) => new { type = "openDay", weekNumber, dayNumber };

    public static object ToggleDayRead(int weekNumber, int dayNumber) =>
        new { type = "toggleDayRead", weekNumber, dayNumber };
}
