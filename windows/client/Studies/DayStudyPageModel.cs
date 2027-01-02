using BiblePlanner.Client.App;
using BiblePlanner.Client.Help;

namespace BiblePlanner.Client.Studies;

public enum DayStudyTab
{
    Summary,
    Context,
    Questions,
}

/// <summary>The study of a day: draws nothing, only turns the shared state into what the page binds to.</summary>
public sealed class DayStudyPageModel(Func<object, Task> send) : Observable
{
    private readonly LeaveOnce _leave = new(send, StudyEvents.Back, TimeProvider.System);
    private DayStudyState? _state;
    private AppTexts? _texts;
    private bool _hasOpened;
    private bool _isAboutToOpen;
    private bool _isLoading = true;
    private string _passages = "";
    private DayStudyContentState? _study;

    public PendingStudyModel Pending { get; } = new(StudyWording.Day);
    public bool IsLoading { get => _isLoading; private set => Set(ref _isLoading, value); }

    /// <summary>What the day reads, empty while it loads.</summary>
    public string Passages { get => _passages; private set => Set(ref _passages, value); }

    /// <summary>What there is to read; null until then.</summary>
    public DayStudyContentState? Study { get => _study; private set => Set(ref _study, value); }

    public void UpdateTexts(AppTexts texts)
    {
        _texts = texts;
        Draw();
    }

    public async Task UpdateAsync(DayStudyState state)
    {
        _state = state;
        // One that exists opens by itself, once: if it fails, the offer to view it stays instead of trying forever.
        _isAboutToOpen = !_hasOpened
                         && state is { Offer.Kind: StudyOfferKind.View, Phase: null, Failure: null, Study: null, IsOpening: false };
        if (state.Offer is { Kind: not StudyOfferKind.View }) _hasOpened = false;
        else if (_isAboutToOpen) _hasOpened = true;
        Draw();
        if (_isAboutToOpen) await send(StudyEvents.Open);
    }

    public Task OpenAsync() => Pending.IsBusy ? Task.CompletedTask : send(StudyEvents.Open);

    public Task RetryAsync() => send(StudyEvents.Retry);

    public Task AskAiAsync() => send(StudyEvents.AskAi);

    /// <summary>What to tell support about a part of the study; null while there is none.</summary>
    public AiReport? Report(DayStudyTab tab)
    {
        if (Study is not { } study || _texts is not { } texts) return null;
        var strings = texts.Strings;
        var (name, text) = tab switch
        {
            DayStudyTab.Context => ("day_study_tab_context", AiReport.Join([study.Context, TextOf(study.Facts)])),
            DayStudyTab.Questions => ("day_study_tab_questions", TextOf(study.Questions)),
            _ => ("day_study_tab_summary", AiReport.Join([study.Overview, TextOf(study.Chapters), string.Join("\n", study.Takeaways)])),
        };
        var place = $"{strings.Get("day_study_title")}: {Passages} ({strings.Get(name)})";
        return AiReport.Of(texts, AiContentSource.DayStudy, place, text);
    }

    public Task GoBackAsync() => _leave.LeaveAsync();

    private static string TextOf(IReadOnlyList<StudyEntryState> entries) =>
        string.Join("\n", entries.Select(entry => $"{entry.Title}: {entry.Text}"));

    private void Draw()
    {
        if (_state is not { } state || _texts is not { } texts) return;
        Passages = state.PassageLabel ?? "";
        var study = state.Phase is null ? state.Study : null;
        Pending.Update(study is null ? state.Offer : null, state.Phase, study is null ? state.Failure : null, state.IsOpening, texts.Strings);
        // The same one comes again with every state, and showing it anew would close what was opened in it.
        if (study?.Overview != Study?.Overview || study?.Context != Study?.Context) Study = study;
        IsLoading = study is null
                    && state is { Phase: null, Failure: null }
                    && (state.Offer is null || _isAboutToOpen || state is { Offer.Kind: StudyOfferKind.View, IsOpening: true });
    }
}
