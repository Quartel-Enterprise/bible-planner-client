using BiblePlanner.Client.App;

namespace BiblePlanner.Client.Studies;

/// <summary>The day page's card, which opens the day's study.</summary>
public sealed class DayStudyCardModel(Func<object, Task> send) : Observable
{
    private static readonly StudyWording Wording = StudyWording.DayCard;

    private DayStudyCardState? _state;
    private AppTexts? _texts;
    private bool _isShown = true;
    private string _button = "";
    private string _longestSubtitle = "";
    private string _longestButton = "";
    private bool _isInView;
    private bool _wasSeen;

    public PendingStudyModel Study { get; } = new(Wording);

    /// <summary>From the start, so what loads in it moves nothing on the page; not once it can't load.</summary>
    public bool IsShown { get => _isShown; private set => Set(ref _isShown, value); }

    /// <summary>Also there while the study is generated, which its page shows; empty until there is something to do.</summary>
    public string Button { get => _button; private set => Set(ref _button, value); }

    /// <summary>The longest it may say, whose room the card keeps whatever it says.</summary>
    public string LongestSubtitle { get => _longestSubtitle; private set => Set(ref _longestSubtitle, value); }

    public string LongestButton { get => _longestButton; private set => Set(ref _longestButton, value); }

    public void UpdateTexts(AppTexts texts)
    {
        _texts = texts;
        LongestSubtitle = Longest(PendingStudyModel.CardSubtitles(Wording, texts.Strings));
        LongestButton = Longest(PendingStudyModel.CardButtons(Wording, texts.Strings));
        Draw();
    }

    public async Task UpdateAsync(DayStudyCardState state)
    {
        _state = state;
        Draw();
        await TellSeenAsync();
    }

    /// <summary>Whether the day's page is the one in view, and not under another.</summary>
    public async Task ShowInViewAsync(bool isInView)
    {
        _isInView = isInView;
        await TellSeenAsync();
    }

    /// <summary>The day goes on without the card.</summary>
    public void Fail() => IsShown = false;

    public Task OpenAsync() => Study.IsBusy ? Task.CompletedTask : send(StudyEvents.Open);

    // Once for each time it gets ready, so nothing else goes on saying what the person saw here.
    private async Task TellSeenAsync()
    {
        var isReady = _state is { Offer.Kind: StudyOfferKind.View, Phase: null };
        if (!isReady) _wasSeen = false;
        if (!isReady || !_isInView || _wasSeen) return;
        _wasSeen = true;
        await send(StudyEvents.Seen);
    }

    private static string Longest(IEnumerable<string> texts) => texts.MaxBy(text => text.Length) ?? "";

    private void Draw()
    {
        if (_texts is not { } texts) return;
        if (_state is not { } state || state is { Offer: null, Phase: null })
        {
            Study.Wait(texts.Strings);
            Button = "";
            return;
        }
        Study.Update(state.Offer, state.Phase, error: null, state.IsOpening && state.Phase is null, texts.Strings);
        // A click does nothing until the offer is known, though the study may be on its way by then.
        Button = state switch
        {
            { Offer: null } => "",
            { Phase: null } => Study.Button,
            _ => texts.Strings.Get("day_study_card_view"),
        };
    }
}
