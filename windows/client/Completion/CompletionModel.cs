using BiblePlanner.Client.App;
using BiblePlanner.Client.Localization;

namespace BiblePlanner.Client.Completion;

/// <summary>A day that was just read and its study, for the dialog and for the reader's banner.</summary>
public sealed class CompletionModel(Func<object, Task> send) : Observable
{
    private CompletionState? _state;
    private AppTexts? _texts;
    private bool _isLoaded;
    private string _kicker = "";
    private string _title = "";
    private string _body = "";
    private string _studyTitle = "";
    private string _studySubtitle = "";
    private string _button = "";
    private string _hint = "";
    private string _bannerTitle = "";
    private string _reminderTitle = "";
    private string _reminderText = "";
    private bool _isReminderOffered;

    public bool IsLoaded { get => _isLoaded; private set => Set(ref _isLoaded, value); }
    public string Kicker { get => _kicker; private set => Set(ref _kicker, value); }
    public string Title { get => _title; private set => Set(ref _title, value); }
    public string Body { get => _body; private set => Set(ref _body, value); }
    public string StudyTitle { get => _studyTitle; private set => Set(ref _studyTitle, value); }
    public string StudySubtitle { get => _studySubtitle; private set => Set(ref _studySubtitle, value); }

    /// <summary>Empty while it loads; past the free limit it leads to the paywall.</summary>
    public string Button { get => _button; private set => Set(ref _button, value); }

    /// <summary>What is left for free, or that nothing is; empty when it doesn't count.</summary>
    public string Hint { get => _hint; private set => Set(ref _hint, value); }

    public string BannerTitle { get => _bannerTitle; private set => Set(ref _bannerTitle, value); }

    /// <summary>The offer of the reading reminder, or what came of accepting it; empty for neither.</summary>
    public string ReminderTitle { get => _reminderTitle; private set => Set(ref _reminderTitle, value); }
    public string ReminderText { get => _reminderText; private set => Set(ref _reminderText, value); }

    /// <summary>Whether the offer waits for an answer.</summary>
    public bool IsReminderOffered { get => _isReminderOffered; private set => Set(ref _isReminderOffered, value); }

    public void UpdateTexts(AppTexts texts)
    {
        _texts = texts;
        Draw();
    }

    public void Update(CompletionState state)
    {
        _state = state;
        Draw();
    }

    public Task OpenStudyAsync() => Button == "" ? Task.CompletedTask : send(CompletionEvents.OpenStudy);

    public Task NeverShowAgainAsync() => send(CompletionEvents.NeverShowAgain);

    public Task AcceptReminderAsync() => send(CompletionEvents.AcceptReminder);

    public Task DeclineReminderAsync() => send(CompletionEvents.DeclineReminder);

    public Task CloseAsync() => send(CompletionEvents.Close);

    private void Draw()
    {
        if (_state?.Day is not { } day || _texts is not { } texts) return;
        var strings = texts.Strings;
        // A plan without a start date has no other day to name.
        var other = day.Timing == DayTiming.ON_TIME || day.PlannedReadDate is not { } date ? null : DayLabel(date, strings);
        Kicker = other is null
            ? strings.Get("day_reading_complete_kicker_today")
            : strings.Get("day_reading_complete_kicker_other_day", other.ToUpper(strings.Culture));
        var count = day.ChapterCount;
        (Title, Body) = (other, day.Timing) switch
        {
            (null, _) => (
                strings.Get("day_reading_complete_title_on_time", day.Reading),
                strings.GetPlural("day_reading_complete_body_on_time", count)),
            (_, DayTiming.OVERDUE) => (
                strings.Get("day_reading_complete_title_overdue", other),
                strings.GetPlural("day_reading_complete_body_overdue", count, other)),
            _ => (
                strings.Get("day_reading_complete_title_early", other),
                strings.GetPlural("day_reading_complete_body_early", count, other)),
        };
        StudyTitle = other is null
            ? strings.Get("day_reading_complete_card_title_today")
            : strings.Get("day_reading_complete_card_title_other_day", other);
        StudySubtitle = strings.GetPluralOf("day_reading_complete_card_subtitle", count, day.Reading, count);
        BannerTitle = other is null
            ? strings.Get("day_reading_complete_banner_title_today", day.Reading)
            : strings.Get("day_reading_complete_banner_title_other_day", other);
        DrawStudy(day.Study, isToday: other is null, strings);
        DrawReminder(day.ReminderOffer, strings);
        IsLoaded = true;
    }

    private void DrawReminder(ReminderOfferState? offer, AppStrings strings)
    {
        var time = offer?.Time?.ToString("t", strings.Culture) ?? "";
        (ReminderTitle, ReminderText) = offer?.Kind switch
        {
            ReminderOfferKind.Offered => (
                strings.Get("day_reading_complete_reminder_title"),
                strings.Get("day_reading_complete_reminder_description", time)),
            ReminderOfferKind.TurnedOn => (
                strings.Get("day_reading_complete_reminder_on_title", time),
                strings.Get("day_reading_complete_reminder_on_description")),
            ReminderOfferKind.NotAllowed => (
                strings.Get("day_reading_complete_reminder_not_allowed_title"),
                strings.Get("day_reading_complete_reminder_not_allowed_description")),
            _ => ("", ""),
        };
        IsReminderOffered = offer?.Kind == ReminderOfferKind.Offered;
    }

    private void DrawStudy(CompletedStudyState? study, bool isToday, AppStrings strings)
    {
        var day = isToday ? "today" : "other_day";
        Button = study?.Kind switch
        {
            CompletedStudyKind.Free => strings.Get($"day_reading_complete_cta_generate_{day}"),
            CompletedStudyKind.Pro => strings.Get($"day_reading_complete_cta_view_{day}"),
            CompletedStudyKind.Exhausted => strings.Get("day_reading_complete_cta_subscribe"),
            _ => "",
        };
        Hint = study switch
        {
            { Kind: CompletedStudyKind.Free, RemainingFree: { } remaining, FreeLimit: { } limit } =>
                strings.GetPlural("day_reading_complete_quota_hint", remaining, limit),
            { Kind: CompletedStudyKind.Exhausted, FreeLimit: { } limit } =>
                strings.GetPlural("day_reading_complete_quota_exhausted", limit),
            _ => "",
        };
    }

    private static string DayLabel(DateOnly date, AppStrings strings) =>
        strings.Get("day_reading_complete_day_label", date.Day, date.ToString("MMMM", strings.Culture));
}
