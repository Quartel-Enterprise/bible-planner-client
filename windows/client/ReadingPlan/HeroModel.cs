using BiblePlanner.Client.App;

namespace BiblePlanner.Client.ReadingPlan;

/// <summary>Today's reading, or where to pick up; without a day once the plan is done. An empty text isn't shown.</summary>
public sealed record HeroModel(
    string Kicker,
    string Title,
    string Date,
    string DayText,
    string Note,
    string SkipToToday,
    string ReadText,
    PlanDayRefState? Day)
{
    internal static HeroModel? Create(PlanStatusState status, AppTexts texts)
    {
        if (status.Mode == PlanMode.Done) return CreateDone(status, texts);
        return status.NextDay is { } day ? CreateReading(status, day, texts) : null;
    }

    private static HeroModel CreateDone(PlanStatusState status, AppTexts texts) => new(
        Kicker: "",
        Title: texts.Strings.Get("reading_plan_done_title"),
        Date: "",
        DayText: texts.Strings.GetPlural("reading_plan_done_subtitle", status.TotalDays),
        Note: "",
        SkipToToday: "",
        ReadText: "",
        Day: null);

    private static HeroModel CreateReading(PlanStatusState status, PlanDayRefState day, AppTexts texts)
    {
        var strings = texts.Strings;
        var date = texts.ShortDate(day.PlannedReadDate);
        var index = day.GlobalIndex;
        return new HeroModel(
            Kicker: strings.Get(status.Mode switch
            {
                PlanMode.New => "reading_plan_hero_kicker_new",
                PlanMode.CaughtUp => "reading_plan_hero_kicker_caughtup",
                PlanMode.Ahead => "reading_plan_hero_kicker_ahead",
                PlanMode.Behind => "reading_plan_hero_kicker_behind",
                _ => "reading_plan_hero_kicker_today",
            }),
            Title: texts.Reading(day.Passages),
            // Ahead and caught up show a later day, so its date would read as today's; behind has it in the day's text.
            Date: status.Mode is PlanMode.New or PlanMode.OnTrack ? date ?? "" : "",
            DayText: status.Mode switch
            {
                PlanMode.Ahead => strings.Get("reading_plan_hero_next_day", index),
                PlanMode.CaughtUp => strings.Get("reading_plan_hero_tomorrow_day", index),
                PlanMode.Behind when date is not null => strings.Get("reading_plan_hero_behind_day", index, date),
                PlanMode.Behind => strings.Get("reading_plan_day_number", index),
                _ => strings.Get("reading_plan_hero_day_of_total", index, status.TotalDays),
            },
            Note: status.Mode switch
            {
                PlanMode.New => strings.Get("reading_plan_hero_new_note"),
                PlanMode.CaughtUp => strings.Get("reading_plan_hero_caughtup_note"),
                PlanMode.Ahead => strings.GetPlural("reading_plan_days_ahead_note", status.DaysAhead),
                PlanMode.Behind => strings.GetPlural("reading_plan_days_behind_reassure", status.DaysBehind),
                _ => "",
            },
            SkipToToday: status is { Mode: PlanMode.Behind, TodayDay: { } today }
                ? strings.Get("reading_plan_hero_skip_to_today", today.GlobalIndex, texts.Reading(today.Passages))
                : "",
            ReadText: strings.Get(status.Mode switch
            {
                PlanMode.New => "reading_plan_hero_primary_start",
                PlanMode.CaughtUp => "reading_plan_hero_primary_read_ahead",
                PlanMode.Ahead => "reading_plan_hero_primary_continue",
                PlanMode.Behind => "reading_plan_hero_primary_resume",
                _ => "reading_plan_hero_primary_read_now",
            }),
            Day: day);
    }
}
