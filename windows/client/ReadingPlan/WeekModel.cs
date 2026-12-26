using System.Collections.ObjectModel;
using BiblePlanner.Client.App;

namespace BiblePlanner.Client.ReadingPlan;

public sealed class WeekModel(int number) : Observable
{
    private string _title = "";
    private string _summary = "";
    private double _progress;
    private bool _isCurrent;
    private bool _isExpanded;
    private bool? _requestedExpanded;

    public int Number { get; } = number;
    public ObservableCollection<DayModel> Days { get; } = [];
    public string Title { get => _title; private set => Set(ref _title, value); }
    public string Summary { get => _summary; private set => Set(ref _summary, value); }

    /// <summary>From 0 to 100.</summary>
    public double Progress { get => _progress; private set => Set(ref _progress, value); }

    public bool IsCurrent { get => _isCurrent; private set => Set(ref _isCurrent, value); }
    public bool IsExpanded { get => _isExpanded; private set => Set(ref _isExpanded, value); }

    /// <summary>Whether the shared code has to be told: not when it, or the last request, already says so.</summary>
    internal bool RequestExpanded(bool isExpanded)
    {
        if (isExpanded == (_requestedExpanded ?? IsExpanded)) return false;
        _requestedExpanded = isExpanded;
        return true;
    }

    internal void ForgetRequest() => _requestedExpanded = null;

    internal void Update(WeekState week, WeekGroup group, int flashTarget, AppTexts texts)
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
        // An answer to an earlier click must not undo the last one.
        if (_requestedExpanded is not null && _requestedExpanded != week.IsExpanded) return;
        _requestedExpanded = null;
        IsExpanded = week.IsExpanded;
    }
}
