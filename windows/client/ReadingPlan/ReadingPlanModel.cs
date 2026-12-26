using System.Collections.ObjectModel;

namespace BiblePlanner.Client.ReadingPlan;

/// <summary>The Plans screen: draws nothing, only turns the shared state into what the page binds to.</summary>
public sealed class ReadingPlanModel(Func<object, Task> send) : Observable
{
    private bool _isLoaded;
    private ReadingPlanType _plan;
    private HeroModel? _hero;
    private ProgressModel? _progress;
    private ReadingPlanState? _state;
    private PlanTexts? _texts;
    private bool _isHeroMarkSent;

    /// <summary>The week the page has to bring into view.</summary>
    public event Action<int>? ScrollRequested;

    /// <summary>A day started flashing; the page times it and calls <see cref="EndFlashAsync"/>.</summary>
    public event Action? FlashStarted;

    public ObservableCollection<SectionModel> Sections { get; } = [];
    public bool IsLoaded { get => _isLoaded; private set => Set(ref _isLoaded, value); }
    public ReadingPlanType Plan { get => _plan; private set => Set(ref _plan, value); }
    public HeroModel? Hero { get => _hero; private set => Set(ref _hero, value); }
    public ProgressModel? Progress { get => _progress; private set => Set(ref _progress, value); }

    public void UpdateTexts(PlanTexts texts)
    {
        _texts = texts;
        Draw();
    }

    public void Update(ReadingPlanState state)
    {
        var previousFlash = _state?.Loaded?.FlashTargetGlobalIndex ?? 0;
        _state = state;
        _isHeroMarkSent = false;
        Draw();
        if (state.Loaded is not { } loaded) return;
        if (loaded.FlashTargetGlobalIndex != 0 && loaded.FlashTargetGlobalIndex != previousFlash) FlashStarted?.Invoke();
        if (state.ScrollToWeekNumber <= 0) return;
        // The first load's own scroll is skipped, so today's reading at the top stays in view, as on the other apps.
        if (!state.ScrollToWeekIsAutomatic) ScrollRequested?.Invoke(state.ScrollToWeekNumber);
        _ = send(ReadingPlanEvents.ScrollToWeekCompleted);
    }

    public Task SelectPlanAsync(ReadingPlanType plan) =>
        plan == Plan ? Task.CompletedTask : send(ReadingPlanEvents.SelectPlan(plan));

    public Task ToggleWeekAsync(WeekModel week) => send(ReadingPlanEvents.ToggleWeek(week.Number));

    public Task ToggleDayReadAsync(DayModel day) => send(ReadingPlanEvents.ToggleDayRead(day.WeekNumber, day.Number));

    public Task MarkHeroReadAsync()
    {
        // The hero's day is a toggle: a second click before the state moves on would mark the day unread again.
        if (_isHeroMarkSent || Hero?.Day is not { } day) return Task.CompletedTask;
        _isHeroMarkSent = true;
        return send(ReadingPlanEvents.ToggleDayRead(day.WeekNumber, day.DayNumber));
    }

    public Task ToggleSectionAsync(SectionModel section) => send(section.Group == WeekGroup.Completed
        ? ReadingPlanEvents.ToggleCompleted
        : ReadingPlanEvents.ToggleUpcoming);

    public Task SkipToTodayAsync() => send(ReadingPlanEvents.SkipToToday);

    public Task EndFlashAsync() => send(ReadingPlanEvents.FlashCompleted);

    // Either may come first: the plan's state or the app's language.
    private void Draw()
    {
        if (_state is null || _texts is null) return;
        Plan = _state.Plan;
        if (_state.Loaded is { } loaded)
        {
            Hero = HeroModel.Create(loaded.Status, _texts);
            Progress = ProgressModel.Create(loaded, _texts);
            Sections.Match(
                [.. loaded.Sections.Select(section => section.Group)],
                section => section.Group,
                group => new SectionModel(group));
            for (var i = 0; i < loaded.Sections.Count; i++) Sections[i].Update(loaded.Sections[i], loaded, _texts);
        }
        IsLoaded = _state.Loaded is not null;
    }
}
