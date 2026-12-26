using System.Collections.ObjectModel;
using BiblePlanner.Client.App;

namespace BiblePlanner.Client.ReadingPlan;

public sealed class SectionModel(WeekGroup group) : Observable
{
    private string _title = "";
    private string _moreText = "";

    public WeekGroup Group { get; } = group;
    public ObservableCollection<WeekModel> Weeks { get; } = [];
    public string Title { get => _title; private set => Set(ref _title, value); }

    /// <summary>The button that shows more or fewer weeks, empty when the group fits.</summary>
    public string MoreText { get => _moreText; private set => Set(ref _moreText, value); }

    internal void Update(WeekSectionState section, LoadedPlanState plan, AppTexts texts)
    {
        Title = texts.Strings.Get(section.Group switch
        {
            WeekGroup.Current when plan.Status.Mode == PlanMode.Behind => "reading_plan_section_current_behind",
            WeekGroup.Current => "reading_plan_section_current",
            WeekGroup.Upcoming => "reading_plan_section_upcoming",
            _ => "reading_plan_section_completed",
        });
        MoreText = section switch
        {
            { TotalWeeks: null } => "",
            { IsExpanded: true } => texts.Strings.Get("reading_plan_see_less"),
            { TotalWeeks: { } total } => texts.Strings.GetPlural(
                "reading_plan_see_more_weeks",
                Math.Max(total - section.Weeks.Count, 0)),
        };
        Weeks.Match(
            [.. section.Weeks.Select(week => week.Number)],
            week => week.Number,
            number => new WeekModel(number));
        for (var i = 0; i < section.Weeks.Count; i++)
        {
            Weeks[i].Update(section.Weeks[i], section.Group, plan.FlashTargetGlobalIndex, texts);
        }
    }
}
