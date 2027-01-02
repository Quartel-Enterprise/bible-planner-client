using BiblePlanner.Client.App;
using BiblePlanner.Client.Connection;
using BiblePlanner.Client.Localization;
using BiblePlanner.Client.Store;

namespace BiblePlanner.Client.Profile;

/// <summary>The Profile tab: draws nothing, only turns the shared state into what the page binds to.</summary>
public sealed class ProfileModel(Func<object, Task> send) : Observable
{
    private const string Separator = " · ";
    private ProfileState? _state;
    private AppTexts? _texts;
    private bool _isLoaded;
    private bool _isLoggedIn;
    private bool _canLogin;
    private bool _isAccountLoading;
    private bool _hasInstagram;
    private bool _canBecomePro;
    private bool _isPro;
    private bool _canDonate;
    private string _accountTitle = "";
    private string _accountSubtitle = "";
    private string _accountName = "";
    private string _email = "";
    private string _name = "";
    private string? _photoUrl;
    private string _annotations = "";
    private string _otherVersions = "";
    private string _theme = "";
    private string _language = "";
    private string _bibleVersion = "";
    private string _startDate = "";
    private string _readingReminder = "";
    private string _studySuggestion = "";
    private string _version = "";
    private string _updateStatus = "";
    private bool _isBusyWithUpdate;
    private StoreUpdateStep _updateStep;
    private string _connectionTrouble = "";

    public bool IsLoaded { get => _isLoaded; private set => Set(ref _isLoaded, value); }
    public bool IsLoggedIn { get => _isLoggedIn; private set => Set(ref _isLoggedIn, value); }
    public bool CanLogin { get => _canLogin; private set => Set(ref _canLogin, value); }
    public bool IsAccountLoading { get => _isAccountLoading; private set => Set(ref _isAccountLoading, value); }
    public bool HasInstagram { get => _hasInstagram; private set => Set(ref _hasInstagram, value); }
    public bool CanBecomePro { get => _canBecomePro; private set => Set(ref _canBecomePro, value); }
    public bool IsPro { get => _isPro; private set => Set(ref _isPro, value); }
    public bool CanDonate { get => _canDonate; private set => Set(ref _canDonate, value); }
    public string AccountTitle { get => _accountTitle; private set => Set(ref _accountTitle, value); }
    public string AccountSubtitle { get => _accountSubtitle; private set => Set(ref _accountSubtitle, value); }

    /// <summary>Which account signing out leaves, empty without one.</summary>
    public string Email { get => _email; private set => Set(ref _email, value); }

    /// <summary>What a screen reader says for the account, which opens its details.</summary>
    public string AccountName { get => _accountName; private set => Set(ref _accountName, value); }

    /// <summary>Whose initials stand for a missing photo, empty for no one.</summary>
    public string Name { get => _name; private set => Set(ref _name, value); }

    public string? PhotoUrl { get => _photoUrl; private set => Set(ref _photoUrl, value); }

    // What each row says under its name, empty while it loads.
    public string Annotations { get => _annotations; private set => Set(ref _annotations, value); }
    public string OtherVersions { get => _otherVersions; private set => Set(ref _otherVersions, value); }
    public string Theme { get => _theme; private set => Set(ref _theme, value); }
    public string Language { get => _language; private set => Set(ref _language, value); }
    public string BibleVersion { get => _bibleVersion; private set => Set(ref _bibleVersion, value); }
    public string StartDate { get => _startDate; private set => Set(ref _startDate, value); }
    public string ReadingReminder { get => _readingReminder; private set => Set(ref _readingReminder, value); }
    public string StudySuggestion { get => _studySuggestion; private set => Set(ref _studySuggestion, value); }
    public string Version { get => _version; private set => Set(ref _version, value); }

    /// <summary>The trouble's title under its row, empty while there is none.</summary>
    public string ConnectionTrouble { get => _connectionTrouble; private set => Set(ref _connectionTrouble, value); }

    /// <summary>The version running, or what is being done about a newer one.</summary>
    public string UpdateStatus { get => _updateStatus; private set => Set(ref _updateStatus, value); }

    public bool IsBusyWithUpdate { get => _isBusyWithUpdate; private set => Set(ref _isBusyWithUpdate, value); }

    /// <summary>Told by the app, which downloads it: the shared code only hears how it ended.</summary>
    public StoreUpdateStep UpdateStep
    {
        get => _updateStep;
        set
        {
            _updateStep = value;
            if (_state is { } state && _texts is { } texts) DrawUpdate(state, texts.Strings);
        }
    }

    /// <summary>Starts over on another process, which hasn't told anything yet.</summary>
    public void Reset()
    {
        _state = null;
        IsLoaded = false;
    }

    public void UpdateTexts(AppTexts texts)
    {
        _texts = texts;
        Draw();
    }

    public void Update(ProfileState state)
    {
        _state = state;
        Draw();
    }

    // Another check while one runs, or while its update downloads, would only ask again for what is on its way.
    public Task OpenAsync(ProfileItem item) =>
        item == ProfileItem.CheckForUpdate && IsBusyWithUpdate ? Task.CompletedTask : send(ProfileEvents.Open(item));

    public Task LoginAsync() => send(ProfileEvents.Login);

    public Task LogoutAsync() => send(ProfileEvents.Logout);

    public Task OpenAccountAsync() => send(ProfileEvents.OpenAccount);

    public Task OpenPhotoAsync() => send(ProfileEvents.OpenPhoto);

    public Task EditAsync() => send(ProfileEvents.Edit);

    public Task OpenSubscriptionAsync() => send(ProfileEvents.OpenSubscription);

    public static AppNotice NoticeOf(ProfileNotice notice, AppStrings strings) => notice switch
    {
        ProfileNotice.LoginRequiresInternet => AppNotice.Error(strings.Get("profile_login_requires_internet")),
        ProfileNotice.LogoutRequiresInternet => AppNotice.Error(strings.Get("profile_logout_requires_internet")),
        ProfileNotice.DeleteAccountRequiresInternet => AppNotice.Error(strings.Get("profile_delete_account_requires_internet")),
        ProfileNotice.UpToDate => AppNotice.Success(strings.Get("profile_up_to_date_message")),
        ProfileNotice.UpdateCheckFailed => AppNotice.Error(strings.Get("profile_update_check_failed_message")),
        _ => AppNotice.Information(strings.Get("profile_no_progress_to_delete_message")),
    };

    private void Draw()
    {
        if (_state is not { } state || _texts is not { } texts) return;
        var strings = texts.Strings;
        DrawAccount(state.Account, strings);
        Annotations = state.Annotations is { } annotations ? AnnotationsText(annotations, strings) : "";
        OtherVersions = string.Join(Separator, (state.Annotations?.OtherVersions ?? []).Select(version =>
            strings.GetPlural("profile_annotations_other_version_count", version.Count, version.Abbreviation)));
        Theme = state.Theme is { } theme ? strings.Get($"profile_theme_{theme.ToString().ToLowerInvariant()}") : "";
        Language = state.Locale is { } locale ? texts.LanguageName(locale) : "";
        BibleVersion = BibleVersionText(state, texts);
        StartDate = state.StartDate is not { } date ? ""
            : date == state.Today ? $"{texts.DateWithYear(date)} ({strings.Get("date_today")})"
            : texts.DateWithYear(date);
        ReadingReminder = state.ReadingReminder switch
        {
            { IsOn: true, Time: var time } => strings.Get("profile_reading_reminder_enabled", time.ToString("t", strings.Culture)),
            { IsOn: false } => strings.Get("profile_reading_reminder_disabled"),
            _ => "",
        };
        StudySuggestion = state.StudySuggestion switch
        {
            StudySuggestionSummary.Dialog => strings.Get("profile_study_suggestion_enabled_dialog"),
            StudySuggestionSummary.Banner => strings.Get("profile_study_suggestion_enabled_banner"),
            StudySuggestionSummary.Off => strings.Get("profile_study_suggestion_disabled"),
            _ => "",
        };
        ConnectionTrouble = state.ConnectionTrouble is { } trouble ? ConnectionTexts.Title(trouble, strings) : "";
        HasInstagram = state.HasInstagram;
        (CanBecomePro, IsPro, CanDonate) = (state.CanBecomePro, state.IsPro, state.CanDonate);
        Version = strings.Get("profile_app_version_disclaimer", state.AppVersion);
        DrawUpdate(state, strings);
        IsLoaded = true;
    }

    private void DrawUpdate(ProfileState state, AppStrings strings)
    {
        UpdateStatus = UpdateStep switch
        {
            StoreUpdateStep.Downloading => strings.Get("in_app_update_downloading"),
            StoreUpdateStep.Waiting => strings.Get("windows_update_waiting"),
            _ when state.IsCheckingForUpdate => strings.Get("profile_check_for_updates_checking"),
            _ => strings.Get("profile_check_for_updates_subtitle", state.AppVersion),
        };
        IsBusyWithUpdate = UpdateStep != StoreUpdateStep.None || state.IsCheckingForUpdate;
    }

    private void DrawAccount(AccountState account, AppStrings strings)
    {
        IsLoggedIn = account.Status == AccountStatus.LoggedIn;
        CanLogin = account.Status == AccountStatus.LoggedOut;
        IsAccountLoading = account.Status == AccountStatus.Loading;
        // An account without a name goes by its email.
        AccountTitle = account.Status switch
        {
            AccountStatus.LoggedIn => account.Name ?? account.Email ?? "",
            AccountStatus.LoggedOut => strings.Get("profile_login_card_title"),
            AccountStatus.Error => strings.Get("profile_login_card_error_title"),
            _ => "",
        };
        AccountSubtitle = account.Status switch
        {
            AccountStatus.LoggedIn => account.Name is null ? "" : account.Email ?? "",
            AccountStatus.LoggedOut => strings.Get("profile_login_card_subtitle"),
            AccountStatus.Error => strings.Get("profile_login_card_error_subtitle"),
            _ => "",
        };
        AccountName = $"{strings.Get("account_details_title")}, {AccountTitle}";
        Email = account.Email ?? "";
        Name = account.Name ?? "";
        PhotoUrl = account.PhotoUrl;
    }

    private static string AnnotationsText(AnnotationsSummaryState summary, AppStrings strings) =>
        summary is { HighlightCount: 0, SavedCount: 0, NoteCount: 0 }
            ? strings.Get("profile_annotations_summary_empty")
            : string.Join(
                Separator,
                strings.GetPlural("profile_annotations_highlight_count", summary.HighlightCount),
                strings.GetPlural("profile_annotations_saved_count", summary.SavedCount),
                strings.GetPlural("profile_annotations_note_count", summary.NoteCount));

    private static string BibleVersionText(ProfileState state, AppTexts texts)
    {
        if (state.BibleVersion is not { } name) return "";
        // Cut, not rounded, so an unfinished download never says 100%.
        return state.DownloadProgress is { } progress ? $"{name} ({texts.Percent(Math.Floor(progress * 100 + 1e-9))})" : name;
    }
}
