using BiblePlanner.Client.App;

namespace BiblePlanner.Client.Studies;

/// <summary>The day page's card, which opens the day's study.</summary>
public sealed class DayStudyCardModel(Func<object, Task> send) : Observable
{
    private DayStudyCardState? _state;
    private AppTexts? _texts;
    private bool _isLoaded;
    private string _button = "";

    public PendingStudyModel Study { get; } = new(StudyWording.DayCard);
    public bool IsLoaded { get => _isLoaded; private set => Set(ref _isLoaded, value); }

    /// <summary>Also there while the study is generated, which its page shows.</summary>
    public string Button { get => _button; private set => Set(ref _button, value); }

    public void UpdateTexts(AppTexts texts)
    {
        _texts = texts;
        Draw();
    }

    public void Update(DayStudyCardState state)
    {
        _state = state;
        Draw();
    }

    public Task OpenAsync() => Study.IsBusy ? Task.CompletedTask : send(StudyEvents.Open);

    private void Draw()
    {
        if (_state is not { } state || _texts is not { } texts) return;
        Study.Update(state.Offer, state.Phase, error: null, state.IsOpening && state.Phase is null, texts.Strings);
        Button = state.Phase is null ? Study.Button : texts.Strings.Get("day_study_card_view");
        IsLoaded = state.Offer is not null;
    }
}
