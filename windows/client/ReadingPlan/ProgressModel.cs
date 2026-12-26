using BiblePlanner.Client.App;

namespace BiblePlanner.Client.ReadingPlan;

/// <summary>How much is read, the streak or the lapse, and a line of motivation. Value goes from 0 to 100.</summary>
public sealed record ProgressModel(
    double Value,
    string Percent,
    string DaysRead,
    string DaysRemaining,
    string Streak,
    string Motivation)
{
    internal static ProgressModel Create(LoadedPlanState plan, AppTexts texts)
    {
        var strings = texts.Strings;
        return new ProgressModel(
            Value: Math.Clamp(plan.Progress, 0, 100),
            Percent: texts.Percent(plan.Progress),
            DaysRead: strings.Get("reading_plan_progress_days_completed", plan.ReadDaysCount, plan.TotalDaysCount),
            DaysRemaining: strings.Get(
                "reading_plan_progress_days_remaining",
                Math.Max(plan.TotalDaysCount - plan.ReadDaysCount, 0)),
            Streak: plan.Status switch
            {
                { Mode: PlanMode.Behind, DaysSinceLastRead: { } days } =>
                    strings.GetPlural("reading_plan_no_read_for_days", days),
                { ShownStreakDays: > 0 and var days } => strings.GetPlural("reading_plan_streak_days_label", days),
                _ => "",
            },
            Motivation: texts.Motivation(plan.Motivation));
    }
}
