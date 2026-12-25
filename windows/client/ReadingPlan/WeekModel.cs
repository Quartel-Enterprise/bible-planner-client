using System.Collections.ObjectModel;

namespace BiblePlanner.Client.ReadingPlan;

public sealed class WeekModel(int number) : Observable
{
    private string _title = "";
    private string _summary = "";
    private double _progress;
    private bool _isCurrent;
    private bool _isExpanded;

    public int Number { get; } = number;
    public ObservableCollection<DayModel> Days { get; } = [];
    public string Title { get => _title; private set => Set(ref _title, value); }
    public string Summary { get => _summary; private set => Set(ref _summary, value); }

    /// <summary>From 0 to 100.</summary>
    public double Progress { get => _progress; private set => Set(ref _progress, value); }

    public bool IsCurrent { get => _isCurrent; private set => Set(ref _isCurrent, value); }
    public bool IsExpanded { get => _isExpanded; private set => Set(ref _isExpanded, value); }

    internal void Update(WeekState week, WeekGroup group, int flashTarget, PlanTexts texts)
    {
        Title = texts.Strings.Get("reading_plan_week_number", week.Number);
        Summary = texts.Strings.Get("reading_plan_week_progress_summary", week.ReadDaysCount, week.TotalDays);
        Progress = 100.0 * week.ReadDaysCount / Math.Max(week.TotalDays, 1);
        IsCurrent = group == WeekGroup.Current;
        Days.Match(
            [.. week.Days.Select(day => day.Number)],
            day => day.Number,
            dayNumber => new DayModel(Number, dayNumber));
        for (var i = 0; i < week.Days.Count; i++) Days[i].Update(week.Days[i], flashTarget, texts);
        IsExpanded = week.IsExpanded;
    }
}
