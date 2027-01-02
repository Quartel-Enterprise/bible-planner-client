using System.Collections.ObjectModel;
using BiblePlanner.Client.App;
using BiblePlanner.Client.Connection;
using BiblePlanner.Client.Localization;

namespace BiblePlanner.Client.Studies;

/// <summary>A study that isn't there to read: offered, being generated or failed.</summary>
public sealed class PendingStudyModel(StudyWording wording) : Observable
{
    // No free plan gives this many, so the text has room for any count.
    private const int LargestLimit = 99;

    private bool _isOffered;
    private bool _isGenerating;
    private bool _isLocked;
    private bool _isBusy;
    private string _title = "";
    private string _subtitle = "";
    private string _badge = "";
    private string _button = "";
    private string _error = "";
    private ConnectionFailure? _connection;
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

    /// <summary>What it does: a locked study leads to the paywall.</summary>
    public string Button { get => _button; private set => Set(ref _button, value); }

    /// <summary>Why it failed, for what has nothing to do with the connection; empty when it didn't.</summary>
    public string Error { get => _error; private set => Set(ref _error, value); }

    /// <summary>What the connection kept from happening; null when it isn't what failed.</summary>
    public ConnectionFailure? Connection { get => _connection; private set => Set(ref _connection, value); }

    /// <summary>The step being done, for a place without room for them all.</summary>
    public string Phase { get => _phase; private set => Set(ref _phase, value); }

    /// <param name="subject">What the texts of the generation name; empty for the day's, which name nothing.</param>
    internal void Update(
        StudyOfferState? offer,
        int? phase,
        StudyFailureState? failure,
        bool isBusy,
        AppStrings strings,
        string subject = "")
    {
        IsGenerating = phase is not null;
        IsOffered = offer is not null && phase is null && failure is null;
        IsLocked = IsOffered && offer!.Kind == StudyOfferKind.Locked;
        IsBusy = isBusy;
        Connection = phase is null && failure?.Cause is { } cause
            ? ConnectionFailure.Of(cause, strings.Get("connection_study_subject"), strings, isCostly: true)
            : null;
        Error = phase is null && failure is { Cause: null } ? strings.Get("study_error") : "";
        if (phase is { } current) DrawPhases(current, strings, subject);
        else if (offer is not null) DrawOffer(offer, strings);
    }

    /// <summary>What it says while it isn't known what there is to do, which holds for all of it.</summary>
    internal void Wait(AppStrings strings)
    {
        (IsGenerating, IsOffered, IsLocked, IsBusy) = (false, false, false, false);
        (Title, Subtitle) = (strings.Get(wording.Name(wording.Title)), strings.Get(wording.Name("view_hint")));
        (Badge, Button, Error, Connection) = ("", "", "", null);
    }

    /// <summary>All that <see cref="Title"/> may say.</summary>
    internal static IEnumerable<string> CardTitles(StudyWording wording, AppStrings strings) =>
        [strings.Get(wording.Name(wording.Title)), strings.Get(wording.GeneratingTitle)];

    /// <summary>All that <see cref="Subtitle"/> may say on a card.</summary>
    internal static IEnumerable<string> CardSubtitles(StudyWording wording, AppStrings strings) =>
    [
        strings.Get(wording.Name("view_hint")),
        strings.Get(wording.Name("generate_hint")),
        strings.Get(wording.Name("generate_hint_pro")),
        strings.Get(wording.Name("exhausted_subtitle"), LargestLimit),
        .. wording.Phases.Select(phase => strings.Get(wording.Name(phase))),
    ];

    /// <summary>All that <see cref="Button"/> may say.</summary>
    internal static IEnumerable<string> CardButtons(StudyWording wording, AppStrings strings) =>
        new[] { "view", "generate", "subscribe" }.Select(name => strings.Get(wording.Name(name)));

    private void DrawPhases(int current, AppStrings strings, string subject)
    {
        Title = strings.Get(wording.GeneratingTitle);
        Phases.Match([.. Enumerable.Range(0, wording.Phases.Count)], phase => phase.Index, index => new StudyPhaseModel(index));
        foreach (var phase in Phases) phase.Update(strings.Get(wording.PhaseName(phase.Index), subject), current);
        Phase = strings.Get(wording.PhaseName(current), subject);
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
            { Kind: StudyOfferKind.Locked } => strings.Get(wording.Name("pro_badge")),
            { RemainingFree: > 0 and var remaining } => strings.Get(wording.Name("quota_free"), remaining),
            _ => "",
        };
        Button = offer.Kind switch
        {
            StudyOfferKind.View => strings.Get(wording.Name("view")),
            StudyOfferKind.Locked => strings.Get(wording.Name("subscribe")),
            _ => strings.Get(wording.Name("generate")),
        };
    }
}
