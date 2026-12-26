using System.Collections.ObjectModel;
using BiblePlanner.Client.App;

namespace BiblePlanner.Client.ReadingPlan;

/// <summary>The Plans screen: draws nothing, only turns the shared state into what the page binds to.</summary>
public sealed class ReadingPlanModel(Func<object, Task> send) : Observable
{
    private bool _isLoaded;
    private ReadingPlanType _plan;
    private HeroModel? _hero;
    private ProgressModel? _progress;
    private ReadingPlanState? _state;
    private AppTexts? _texts;
    private bool _isHeroMarkSent;
    private ReadingPlanType? _requestedPlan;

    /// <summary>The week the page has to bring into view.</summary>
    public event Action<int>? ScrollRequested;

    /// <summary>A day started flashing; the page times it and calls <see cref="EndFlashAsync"/>.</summary>
    public event Action? FlashStarted;

    public ObservableCollection<SectionModel> Sections { get; } = [];
    public bool IsLoaded { get => _isLoaded; private set => Set(ref _isLoaded, value); }

    /// <summary>The order the person picked last, which the weeks follow once the shared code answers.</summary>
    public ReadingPlanType Plan { get => _plan; private set => Set(ref _plan, value); }
    public HeroModel? Hero { get => _hero; private set => Set(ref _hero, value); }
    public ProgressModel? Progress { get => _progress; private set => Set(ref _progress, value); }

    /// <summary>Forgets what was asked of a screen of the shared code that is gone. What it drew stays.</summary>
    public void Reset()
    {
        _state = null;
        _isHeroMarkSent = false;
        _requestedPlan = null;
        foreach (var week in Sections.SelectMany(section => section.Weeks)) week.ForgetRequest();
    }

    public void UpdateTexts(AppTexts texts)
    {
        _texts = texts;
        Draw();
    }

    public void Update(ReadingPlanState state)
    {
        var previous = _state?.Loaded is null ? null : _state;
        _state = state;
        _isHeroMarkSent = false;
        Draw();
        if (state.Loaded is not { } loaded) return;
        var flash = loaded.FlashTargetGlobalIndex;
        if (flash != 0 && flash != previous?.Loaded?.FlashTargetGlobalIndex) FlashStarted?.Invoke();
        // The request stays in the state until the shared code hears it is done, so the same one isn't a new one.
        var isSameScroll = state.ScrollToWeekNumber == previous?.ScrollToWeekNumber
                           && state.ScrollToWeekIsAutomatic == previous.ScrollToWeekIsAutomatic;
        if (state.ScrollToWeekNumber <= 0 || isSameScroll) return;
        // The first load's own scroll is skipped, so today's reading at the top stays in view, as on the other apps.
        if (!state.ScrollToWeekIsAutomatic) ScrollRequested?.Invoke(state.ScrollToWeekNumber);
        _ = send(ReadingPlanEvents.ScrollToWeekCompleted);
    }

    public Task SelectPlanAsync(ReadingPlanType plan)
    {
        if (plan == Plan) return Task.CompletedTask;
        _requestedPlan = plan;
        Plan = plan;
        return send(ReadingPlanEvents.SelectPlan(plan));
    }

    public Task ExpandWeekAsync(WeekModel week, bool isExpanded) => week.RequestExpanded(isExpanded)
        ? send(ReadingPlanEvents.ToggleWeek(week.Number))
        : Task.CompletedTask;

    public Task ToggleDayReadAsync(DayModel day) => send(ReadingPlanEvents.ToggleDayRead(day.WeekNumber, day.Number));

    public Task OpenDayAsync(DayModel day) => send(ReadingPlanEvents.OpenDay(day.WeekNumber, day.Number));

    public Task OpenOptionsAsync() => send(ReadingPlanEvents.OpenOptions);

    public Task DismissOptionsAsync() => send(ReadingPlanEvents.DismissOptions);

    public Task EditStartDateAsync() => send(ReadingPlanEvents.EditStartDate);

    public Task DeleteProgressAsync() => send(ReadingPlanEvents.DeleteProgress);

    public Task ReadHeroAsync() => Hero?.Day is { } day
        ? send(ReadingPlanEvents.ResumeReading(day.WeekNumber, day.DayNumber))
        : Task.CompletedTask;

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
        // An answer to an earlier pick must not undo the last one.
        if (_requestedPlan is null || _requestedPlan == _state.Plan)
        {
            _requestedPlan = null;
            Plan = _state.Plan;
        }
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
