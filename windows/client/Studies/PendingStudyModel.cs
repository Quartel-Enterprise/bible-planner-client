using System.Collections.ObjectModel;
using BiblePlanner.Client.App;
using BiblePlanner.Client.Localization;

namespace BiblePlanner.Client.Studies;

/// <summary>A study that isn't there to read: offered, being generated or failed.</summary>
public sealed class PendingStudyModel(StudyWording wording) : Observable
{
    private bool _isOffered;
    private bool _isGenerating;
    private bool _isLocked;
    private bool _isBusy;
    private string _title = "";
    private string _subtitle = "";
    private string _badge = "";
    private string _button = "";
    private string _error = "";
    private string _phase = "";

    public ObservableCollection<StudyPhaseModel> Phases { get; } = [];
    public bool IsOffered { get => _isOffered; private set => Set(ref _isOffered, value); }
    public bool IsGenerating { get => _isGenerating; private set => Set(ref _isGenerating, value); }

    /// <summary>Whether the free studies ran out.</summary>
    public bool IsLocked { get => _isLocked; private set => Set(ref _isLocked, value); }

    /// <summary>Whether what the button does is on its way.</summary>
    public bool IsBusy { get => _isBusy; private set => Set(ref _isBusy, value); }

    public string Title { get => _title; private set => Set(ref _title, value); }
    public string Subtitle { get => _subtitle; private set => Set(ref _subtitle, value); }

    /// <summary>What is left for free, or why it isn't counted; empty for nothing to say.</summary>
    public string Badge { get => _badge; private set => Set(ref _badge, value); }

    /// <summary>Empty when there is nothing to do: a locked study waits for the paywall, which isn't in this app.</summary>
    public string Button { get => _button; private set => Set(ref _button, value); }

    /// <summary>Why it failed; empty when it didn't.</summary>
    public string Error { get => _error; private set => Set(ref _error, value); }

    /// <summary>The step being done, for a place without room for them all.</summary>
    public string Phase { get => _phase; private set => Set(ref _phase, value); }

    /// <param name="subject">What the texts of the generation name; empty for the day's, which name nothing.</param>
    internal void Update(
        StudyOfferState? offer,
        int? phase,
        StudyError? error,
        bool isBusy,
        AppStrings strings,
        string subject = "")
    {
        IsGenerating = phase is not null;
        IsOffered = offer is not null && phase is null && error is null;
        IsLocked = IsOffered && offer!.Kind == StudyOfferKind.Locked;
        IsBusy = isBusy;
        Error = phase is null ? ErrorText(error, strings) : "";
        if (phase is { } current) DrawPhases(current, strings, subject);
        else if (offer is not null) DrawOffer(offer, strings);
    }

    private static string ErrorText(StudyError? error, AppStrings strings) => error switch
    {
        StudyError.Offline => strings.Get("study_error_offline"),
        StudyError.Generic => strings.Get("study_error"),
        _ => "",
    };

    private void DrawPhases(int current, AppStrings strings, string subject)
    {
        Title = strings.Get(wording.GeneratingTitle);
        Phases.Match([.. Enumerable.Range(0, wording.Phases.Count)], phase => phase.Index, index => new StudyPhaseModel(index));
        foreach (var phase in Phases) phase.Update(strings.Get(wording.Name(wording.Phases[phase.Index]), subject), current);
        // Past the last one, the study is about to show.
        Phase = Phases[Math.Clamp(current, 0, Phases.Count - 1)].Text;
        // The card has no room for it.
        Subtitle = strings.GetOrNull(wording.Name("generating_subtitle")) is null
            ? Phase
            : strings.Get(wording.Name("generating_subtitle"), subject);
        (Badge, Button) = ("", "");
    }

    private void DrawOffer(StudyOfferState offer, AppStrings strings)
    {
        Title = strings.Get(wording.Name(wording.Title));
        Subtitle = offer.Kind switch
        {
            StudyOfferKind.View => strings.Get(wording.Name("view_hint")),
            StudyOfferKind.Locked => strings.Get(wording.Name("exhausted_subtitle"), offer.FreeLimit ?? 0),
            _ => strings.Get(wording.Name(offer.IsPro ? "generate_hint_pro" : "generate_hint")),
        };
        Badge = offer switch
        {
            { Kind: StudyOfferKind.Unknown } => "",
            { Kind: StudyOfferKind.View } => strings.Get(wording.Name("generated")),
            { IsPro: true } or { Kind: StudyOfferKind.Locked } => strings.Get(wording.Name("pro_badge")),
            { RemainingFree: > 0 and var remaining } => strings.Get(wording.Name("quota_free"), remaining),
            _ => "",
        };
        Button = offer.Kind switch
        {
            StudyOfferKind.View => strings.Get(wording.Name("view")),
            StudyOfferKind.Locked => "",
            _ => strings.Get(wording.Name("generate")),
        };
    }
}
