using System.Collections.ObjectModel;
using BiblePlanner.Client.App;
using BiblePlanner.Client.Localization;

namespace BiblePlanner.Client.Studies;

/// <summary>The studies being generated, or ready, while their page isn't in view.</summary>
public sealed record BackgroundStudiesState(IReadOnlyList<BackgroundStudyState> Studies);

public sealed record BackgroundStudyState(string Key, string Reading, int Phase, bool IsReady);

public static class BackgroundStudiesEvents
{
    public static object Open(string key) => new { type = "open", key };

    public static object Dismiss(string key) => new { type = "dismiss", key };
}

public sealed class BackgroundStudyModel(string key) : Observable
{
    private string _title = "";
    private string _subtitle = "";
    private string _openText = "";
    private string _dismissName = "";
    private bool _isReady;

    public string Key { get; } = key;
    public string Title { get => _title; private set => Set(ref _title, value); }
    public string Subtitle { get => _subtitle; private set => Set(ref _subtitle, value); }
    public string OpenText { get => _openText; private set => Set(ref _openText, value); }

    /// <summary>What a screen reader says for the button that takes it away.</summary>
    public string DismissName { get => _dismissName; private set => Set(ref _dismissName, value); }

    public bool IsReady { get => _isReady; private set => Set(ref _isReady, value); }

    internal void Update(BackgroundStudyState state, AppStrings strings)
    {
        var phases = StudyWording.Day.Phases;
        IsReady = state.IsReady;
        Title = strings.Get(
            state.IsReady ? "day_study_background_done_title" : "day_study_background_generating_title",
            state.Reading);
        Subtitle = strings.Get(state.IsReady
            ? "day_study_background_done_subtitle"
            : StudyWording.Day.Name(phases[Math.Clamp(state.Phase, 0, phases.Count - 1)]));
        OpenText = strings.Get("day_study_background_open");
        DismissName = $"{strings.Get("day_study_background_dismiss")}, {Title}";
    }
}

/// <summary>Stands over every page: draws nothing, only turns the shared state into what the window binds to.</summary>
public sealed class BackgroundStudiesModel : Observable
{
    private Func<object, Task> _send = _ => Task.CompletedTask;
    private BackgroundStudiesState _state = new([]);
    private AppStrings? _strings;

    public ObservableCollection<BackgroundStudyModel> Studies { get; } = [];

    /// <summary>Starts over on another process, which hasn't told anything yet.</summary>
    public void Connect(Func<object, Task> send)
    {
        _send = send;
        Update(new BackgroundStudiesState([]));
    }

    public void UpdateTexts(AppStrings strings)
    {
        _strings = strings;
        Draw();
    }

    public void Update(BackgroundStudiesState state)
    {
        _state = state;
        Draw();
    }

    public Task OpenAsync(BackgroundStudyModel study) => _send(BackgroundStudiesEvents.Open(study.Key));

    public Task DismissAsync(BackgroundStudyModel study) => _send(BackgroundStudiesEvents.Dismiss(study.Key));

    private void Draw()
    {
        if (_strings is not { } strings) return;
        Studies.Match([.. _state.Studies.Select(study => study.Key)], study => study.Key, key => new BackgroundStudyModel(key));
        for (var i = 0; i < _state.Studies.Count; i++) Studies[i].Update(_state.Studies[i], strings);
    }
}
