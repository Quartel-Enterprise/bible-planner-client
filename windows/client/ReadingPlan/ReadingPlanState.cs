namespace BiblePlanner.Client.ReadingPlan;

public enum ReadingPlanType
{
    CHRONOLOGICAL,
    BOOKS,
}

public enum PlanMode
{
    New,
    OnTrack,
    CaughtUp,
    Ahead,
    Behind,
    Done,
}

public enum WeekGroup
{
    Current,
    Upcoming,
    Completed,
}

public sealed record ReadingPlanState(
    ReadingPlanType Plan,
    LoadedPlanState? Loaded,
    int ScrollToWeekNumber,
    bool ScrollToWeekIsAutomatic);

public sealed record LoadedPlanState(
    double Progress,
    int ReadDaysCount,
    int TotalDaysCount,
    MotivationState Motivation,
    PlanStatusState Status,
    IReadOnlyList<WeekSectionState> Sections,
    int FlashTargetGlobalIndex);

public sealed record MotivationState(string Key, string? BookId);

public sealed record PlanStatusState(
    PlanMode Mode,
    PlanDayRefState? NextDay,
    PlanDayRefState? TodayDay,
    int TotalDays,
    int ShownStreakDays,
    int DaysAhead,
    int DaysBehind,
    int? DaysSinceLastRead);

public sealed record PlanDayRefState(
    int WeekNumber,
    int DayNumber,
    int GlobalIndex,
    IReadOnlyList<PassageState> Passages,
    DateOnly? PlannedReadDate);

public sealed record PassageState(string BookId, string? ChapterRanges);

public sealed record WeekSectionState(
    WeekGroup Group,
    IReadOnlyList<WeekState> Weeks,
    int? TotalWeeks,
    bool IsExpanded);

public sealed record WeekState(
    int Number,
    int ReadDaysCount,
    int TotalDays,
    bool IsExpanded,
    IReadOnlyList<DayState> Days);

public sealed record DayState(
    int Number,
    int GlobalIndex,
    bool IsRead,
    bool IsToday,
    bool IsOverdue,
    bool IsActive,
    bool IsAccented,
    bool ShouldShowYear,
    DateOnly? PlannedReadDate,
    IReadOnlyList<PassageState> Passages);
