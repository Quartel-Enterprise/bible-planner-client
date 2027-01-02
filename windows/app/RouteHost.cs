using System.Text.Json;
using BiblePlanner.App.Account;
using BiblePlanner.App.Annotations;
using BiblePlanner.App.Books;
using BiblePlanner.App.Chat;
using BiblePlanner.App.Completion;
using BiblePlanner.App.Connection;
using BiblePlanner.App.Days;
using BiblePlanner.App.Dialogs;
using BiblePlanner.App.Donation;
using BiblePlanner.App.EditProfile;
using BiblePlanner.App.Episodes;
using BiblePlanner.App.Help;
using BiblePlanner.App.Legal;
using BiblePlanner.App.Listening;
using BiblePlanner.App.Paywall;
using BiblePlanner.App.Preferences;
using BiblePlanner.App.Reader;
using BiblePlanner.App.ReleaseNotes;
using BiblePlanner.App.Reminders;
using BiblePlanner.App.SignIn;
using BiblePlanner.App.Studies;
using BiblePlanner.App.Subscription;
using BiblePlanner.App.Verses;
using BiblePlanner.App.Versions;
using BiblePlanner.Client.Account;
using BiblePlanner.Client.Annotations;
using BiblePlanner.Client.App;
using BiblePlanner.Client.Books;
using BiblePlanner.Client.Bridge;
using BiblePlanner.Client.Chat;
using BiblePlanner.Client.Completion;
using BiblePlanner.Client.Connection;
using BiblePlanner.Client.Days;
using BiblePlanner.Client.Dialogs;
using BiblePlanner.Client.Donation;
using BiblePlanner.Client.Downloads;
using BiblePlanner.Client.EditProfile;
using BiblePlanner.Client.Episodes;
using BiblePlanner.Client.Help;
using BiblePlanner.Client.Legal;
using BiblePlanner.Client.Listening;
using BiblePlanner.Client.Localization;
using BiblePlanner.Client.Navigation;
using BiblePlanner.Client.Paywall;
using BiblePlanner.Client.Preferences;
using BiblePlanner.Client.Reader;
using BiblePlanner.Client.ReleaseNotes;
using BiblePlanner.Client.Reminders;
using BiblePlanner.Client.SignIn;
using BiblePlanner.Client.Studies;
using BiblePlanner.Client.Subscription;
using BiblePlanner.Client.Verses;
using BiblePlanner.Client.Versions;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Input;
using Microsoft.UI.Xaml.Media;

namespace BiblePlanner.App;

/// <summary>Draws the back stack of the shared code over the main screen: opens what joins it and closes what leaves.</summary>
public sealed class RouteHost(
    Panel pages,
    DialogQueue dialogs,
    nint window,
    Action<bool> onPageChanged,
    Action<AppNotice> showNotice,
    Action<bool> setFullScreen)
{
    // As long as the other apps take.
    private const int LongestProfileName = 50;
    private readonly List<OpenPage> _pages = [];
    private BridgeClient? _bridge;
    private AppTexts? _texts;
    private NavigationState? _state;
    private RouteStack _shown = RouteStack.Empty;
    // Closed one by one, so each is in view for a moment while those over it go, and nobody sees what it shows.
    private readonly HashSet<int> _leaving = [];
    private IRouteOverlay? _overlay;
    private Task<BridgeScreen>? _dialogScreen;
    private VersePanel? _panel;
    private Task<BridgeScreen>? _panelScreen;

    /// <summary>Starts over on another process, or on none, without telling the one that is gone.</summary>
    public void Connect(BridgeClient? bridge)
    {
        _bridge = bridge;
        _state = null;
        _shown = RouteStack.Empty;
        _leaving.Clear();
        _dialogScreen = null;
        LeaveOverlay();
        _panelScreen = null;
        LeavePanel();
        foreach (var page in _pages.ToArray()) Leave(page);
        ShowTopPage();
    }

    public void ApplyTexts(AppTexts texts)
    {
        _texts = texts;
        foreach (var page in _pages) page.Page.ApplyTexts(texts);
        _panel?.ApplyTexts(texts);
        Draw();
    }

    public void Update(NavigationState state)
    {
        _state = state;
        Draw();
    }

    /// <summary>The window is in front again, perhaps back from Windows' settings.</summary>
    public Task ResumeAsync() => (_overlay as ReadingReminderDialog)?.ResumeAsync() ?? Task.CompletedTask;

    /// <summary>Whether there was a menu or a page over the main screen to go back from.</summary>
    public bool GoBack()
    {
        if (_overlay?.Close() == true) return true;
        // A dialog has its own answers, and a way back sent meanwhile would leave what is under it.
        if (_shown.Dialog is not null)
        {
            CancelWaitingDialog();
            return true;
        }
        if (ClosePanel()) return true;
        if (_pages.Count == 0) return false;
        _ = _pages[^1].Page.GoBackAsync();
        return true;
    }

    /// <summary>How much of the bottom of the page in view is taken by what it suggests there.</summary>
    public double BannerHeight => ReaderInView?.BannerHeight ?? 0;

    /// <summary>Gives the focus to the long text of the page in view. False without one to read.</summary>
    public bool FocusText() => _pages.LastOrDefault()?.Page.FocusText() == true;

    private ReaderPage? ReaderInView => _pages.LastOrDefault()?.Page as ReaderPage;

    /// <summary>The page in view, over the main screen; null without one.</summary>
    public FrameworkElement? PageInView => _pages.LastOrDefault()?.View;

    /// <summary>How much of the end of the page in view something of its own stands over.</summary>
    public double CoveredHeight => (_pages.LastOrDefault()?.Page as ReaderPage)?.CoveredHeight ?? 0;

    /// <summary>Whether the page in view is the player, which has all that its bar has.</summary>
    public bool IsPlayerInView => _pages.LastOrDefault()?.Page is PlayerPage;

    /// <summary>Whether the page in view shows by itself how that download ended: an episode's is only on its book's pages.</summary>
    public bool Shows(DownloadsAction download, AppTexts texts) => download.BookId is { } book
        ? PageInView switch
        {
            SeriesPage series => series.Model.BookId == book,
            EpisodePlayerPage player => player.Model.BookName == texts.BookName(book) && player.Model.EpisodeNumber == download.Episode,
            _ => false,
        }
        : PageInView is VersionsPage;

    // One that still waits for its state, which may never come, has nothing on screen to answer.
    private bool CancelWaitingDialog()
    {
        if (_overlay is not null || _shown.Dialog is not { } dialog) return false;
        CloseRequested?.Invoke(dialog.Id);
        return true;
    }

    /// <summary>
    /// Whether something stood beside the page in view, which leaves the selection it is about, or the page had
    /// something of its own to leave.
    /// </summary>
    public bool ClosePanel()
    {
        if (_shown.Dialog is null && _pages.LastOrDefault()?.Page.LeaveInner() == true) return true;
        // Closing it leaves whatever is on top of the stack, so one under something else goes by its id.
        if (_panel is null || _shown.Dialog is not null || _pages.LastOrDefault()?.Page is not ReaderPage) return false;
        if (_state?.Routes.LastOrDefault() == _shown.Panel) _ = _panel.Model.CloseAsync();
        else if (_shown.Panel is { } panel) CloseRequested?.Invoke(panel.Id);
        return true;
    }

    /// <summary>Leaves every page, and what stands beside them, for the main screen; a dialog has to be answered first.</summary>
    public void GoToMainScreen()
    {
        if (_overlay?.Close() != true && _shown.Dialog is not null && !CancelWaitingDialog()) return;
        if (_shown.Panel is { } panel) CloseRequested?.Invoke(panel.Id);
        foreach (var page in _shown.Pages.Reverse())
        {
            _leaving.Add(page.Id);
            CloseRequested?.Invoke(page.Id);
        }
    }

    private void Draw()
    {
        if (_bridge is not { } bridge || _texts is not { } texts || _state is null) return;
        var next = RouteStack.From(_state);
        var previous = _shown;
        _shown = next;
        if (next.Dialog != previous.Dialog)
        {
            Close(ref _dialogScreen);
            LeaveOverlay();
        }
        if (next.Panel != previous.Panel)
        {
            Close(ref _panelScreen);
            LeavePanel();
        }
        DrawPages(bridge, next.Pages, texts);
        if (next.Panel != previous.Panel && next.Panel is { } panel) OpenPanel(bridge, panel, texts);
        if (next.Dialog != previous.Dialog && next.Dialog is { } dialog) OpenDialog(bridge, dialog, texts);
    }

    // A page another one covers stays as it was, so going back finds its place and what was typed.
    private void DrawPages(BridgeClient bridge, IReadOnlyList<RouteState> routes, AppTexts texts)
    {
        var top = _pages.LastOrDefault();
        foreach (var page in _pages.Where(page => !routes.Contains(page.Route)).ToArray())
        {
            _ = CloseAsync(page.Screen);
            if (page.Extra is { } extra) _ = CloseAsync(extra);
            if (page.Banner is { } banner) _ = CloseAsync(banner);
            Leave(page);
        }
        foreach (var route in routes)
        {
            if (_pages.All(page => page.Route != route)) Open(bridge, route, texts);
        }
        // In the stack's order, since an entry can be replaced where it sits and its page opens last.
        var order = routes.Select((route, index) => (route, index)).ToDictionary(entry => entry.route, entry => entry.index);
        _pages.Sort((first, second) => order[first.Route].CompareTo(order[second.Route]));
        if (_pages.LastOrDefault() != top) ShowTopPage();
    }

    private void ShowTopPage()
    {
        var top = _pages.LastOrDefault();
        foreach (var page in _pages)
        {
            var isTop = page == top;
            if (!isTop && page.View.Visibility == Visibility.Visible) page.Focused = FocusWithin.Find(page.View);
            page.View.Visibility = isTop ? Visibility.Visible : Visibility.Collapsed;
            if (page.Page is DayPage day) day.Study.ShowInView(isTop && !_leaving.Contains(page.Route.Id));
        }
        onPageChanged(top is not null);
        if (top?.Focused is not { } focused) return;
        // Back where the page over it was opened from.
        pages.UpdateLayout();
        focused.Focus(FocusState.Programmatic);
        top.Focused = null;
    }

    private void Open(BridgeClient bridge, RouteState route, AppTexts texts)
    {
        Task<BridgeScreen>? screen = null;
        Task<BridgeScreen>? extra = null;
        IRoutePage view;
        Task Send(object screenEvent) => SendAsync(screen, screenEvent);
        void Fail(string message) => OnOpenFailed(bridge, route, message);
        switch (route.Kind)
        {
            case RouteKind.BookDetails:
                Task<BridgeScreen>? bookSeries = null;
                var book = new BookPage(Send, seriesEvent => SendAsync(bookSeries, seriesEvent), dialogs, texts)
                {
                    Covers = { Bridge = bridge },
                };
                // Without it the book has no series, and is still a book.
                extra = bookSeries = bridge.OpenAsync<BookSeriesState>(
                    "bookSeries",
                    route.Id,
                    book.SeriesModel.Update,
                    // In the app's language now, which may have changed since the page opened.
                    action => showNotice(action.Deserialize<EpisodeNotice>(BridgeJson.Options)!.ToNotice((_texts ?? texts).Strings)),
                    message => AppLog.Write($"The book's series didn't open: {message}"));
                screen = bridge.OpenAsync<BookDetailsState>("bookDetails", route.Id, book.Model.Update, _ => { }, Fail);
                view = book;
                break;
            case RouteKind.Day:
                Task<BridgeScreen>? card = null;
                var day = new DayPage(Send, cardEvent => SendAsync(card, cardEvent), dialogs, showNotice, texts);
                // Without it the day has no card, and is still a day.
                extra = card = bridge.OpenAsync<DayStudyCardState>(
                    "dayStudyCard",
                    route.Id,
                    day.Study.Update,
                    action =>
                    {
                        // The study's page follows the same generation, and says it itself.
                        if (_pages.LastOrDefault()?.Page is DayStudyPage) return;
                        day.Handle(action.Deserialize<StudyNotice>(BridgeJson.Options)!);
                    },
                    message =>
                    {
                        day.Study.Fail();
                        AppLog.Write($"The day's study card didn't open: {message}");
                    });
                screen = bridge.OpenAsync<DayScreenState>(
                    "day",
                    route.Id,
                    day.Model.Update,
                    action => day.Handle(action.Deserialize<DayAction>(BridgeJson.Options)!),
                    Fail);
                view = day;
                break;
            case RouteKind.Reader:
                Task<BridgeScreen>? listening = null;
                var reader = new ReaderPage(Send, listeningEvent => SendAsync(listening, listeningEvent), texts);
                // Without it the text can still be read, only not heard.
                extra = listening = bridge.OpenAsync<ReaderListeningState>(
                    "readerListening",
                    route.Id,
                    reader.Listening.Update,
                    _ => { },
                    message => AppLog.Write($"The reader's audio didn't open: {message}"));
                screen = bridge.OpenAsync<ReaderState>("reader", route.Id, reader.Update, _ => { }, Fail);
                view = reader;
                break;
            case RouteKind.BibleVersions:
                var versions = new VersionsPage(Send, texts);
                screen = bridge.OpenAsync<VersionsState>("bibleVersions", route.Id, versions.Model.Update, _ => { }, Fail);
                view = versions;
                break;
            case RouteKind.Annotations:
                var annotations = new AnnotationsPage(Send, dialogs, showNotice, texts);
                screen = bridge.OpenAsync<AnnotationsState>(
                    "annotations",
                    route.Id,
                    annotations.Model.Update,
                    action => annotations.Handle(action.Deserialize<AnnotationsAction>(BridgeJson.Options)!),
                    Fail);
                view = annotations;
                break;
            case RouteKind.AccountDetails:
                var account = new AccountDetailsPage(Send, showNotice, texts);
                screen = bridge.OpenAsync<AccountDetailsState>(
                    "accountDetails",
                    route.Id,
                    account.Model.Update,
                    action => account.Handle(action.Deserialize<AccountDetailsAction>(BridgeJson.Options)!),
                    Fail);
                view = account;
                break;
            case RouteKind.CropPhoto:
                var crop = new CropPhotoPage(Send, texts);
                screen = bridge.OpenAsync<CropPhotoState>("cropPhoto", route.Id, crop.Update, ShowPhotoNotice, Fail);
                view = crop;
                break;
            case RouteKind.DayStudy:
                var dayStudy = new DayStudyPage(Send, dialogs, TellReport, showNotice, texts);
                screen = bridge.OpenAsync<DayStudyState>(
                    "dayStudy",
                    route.Id,
                    dayStudy.Update,
                    action => dayStudy.Handle(action.Deserialize<StudyNotice>(BridgeJson.Options)!),
                    Fail);
                view = dayStudy;
                break;
            case RouteKind.ChapterStudy:
                var chapterStudy = new ChapterStudyPage(Send, dialogs, TellReport, texts);
                screen = bridge.OpenAsync<ChapterStudyState>("chapterStudy", route.Id, chapterStudy.Model.Update, _ => { }, Fail);
                view = chapterStudy;
                break;
            case RouteKind.Chat:
                var chat = new ChatPage(Send, dialogs, TellReport, texts);
                screen = bridge.OpenAsync<ChatState>(
                    "chat",
                    route.Id,
                    chat.Model.Update,
                    action => chat.Handle(action.Deserialize<ChatAction>(BridgeJson.Options)!),
                    Fail);
                view = chat;
                break;
            case RouteKind.Series:
                var series = new SeriesPage(Send, dialogs, showNotice, texts)
                {
                    Covers = { Bridge = bridge },
                };
                screen = bridge.OpenAsync<SeriesState>(
                    "series",
                    route.Id,
                    series.Model.Update,
                    action => series.Handle(action.Deserialize<EpisodeNotice>(BridgeJson.Options)!),
                    Fail);
                view = series;
                break;
            case RouteKind.EpisodePlayer:
                var episode = new EpisodePlayerPage(Send, dialogs, showNotice, setFullScreen, texts);
                screen = bridge.OpenAsync<EpisodePlayerState>(
                    "episodePlayer",
                    route.Id,
                    episode.Model.Update,
                    action => episode.Handle(action.Deserialize<EpisodePlayerAction>(BridgeJson.Options)!),
                    Fail);
                view = episode;
                break;
            case RouteKind.ReleaseNotes:
                var notes = new ReleaseNotesPage(Send, texts);
                screen = bridge.OpenAsync<ReleaseNotesState>("releaseNotes", route.Id, notes.Model.Update, OpenLink, Fail);
                view = notes;
                break;
            case RouteKind.Paywall:
                var paywall = new PaywallPage(Send, showNotice, texts);
                screen = bridge.OpenAsync<PaywallState>(
                    "paywall",
                    route.Id,
                    paywall.Model.Update,
                    action => paywall.Handle(action.Deserialize<PaywallAction>(BridgeJson.Options)!),
                    Fail);
                view = paywall;
                break;
            case RouteKind.Subscription:
                var subscription = new SubscriptionPage(Send, dialogs, texts);
                screen = bridge.OpenAsync<SubscriptionState>("subscription", route.Id, subscription.Model.Update, OpenLink, Fail);
                view = subscription;
                break;
            case RouteKind.Legal:
                var legal = new LegalPage(Send, texts);
                screen = bridge.OpenAsync<LegalState>(
                    "legal",
                    route.Id,
                    legal.Model.Update,
                    action => legal.Handle(action.Deserialize<LegalAction>(BridgeJson.Options)!),
                    Fail);
                view = legal;
                break;
            case RouteKind.Player:
                var player = new PlayerPage(Send, texts);
                screen = bridge.OpenAsync<PlayerState>("player", route.Id, player.Model.Update, _ => { }, Fail);
                view = player;
                break;
            case RouteKind.ShareVerseImage:
                var image = new ShareImagePage(Send, window, showNotice, texts);
                screen = bridge.OpenAsync<ShareImageState>(
                    "shareVerseImage",
                    route.Id,
                    image.Update,
                    action => image.Handle(action.Deserialize<ShareImageAction>(BridgeJson.Options)!),
                    Fail);
                view = image;
                // The choice it was opened from has been made, and would ask again on the way back.
                foreach (var choice in _state!.Routes.Where(entry => entry.Kind == RouteKind.ShareVerse))
                {
                    CloseRequested?.Invoke(choice.Id);
                }
                break;
            default:
                throw new InvalidOperationException($"{route.Kind} has no page");
        }
        var page = new OpenPage(route, view, screen, extra);
        _pages.Add(page);
        if (view is ReaderPage opened) FollowCompletion(bridge, page, opened);
        pages.Children.Add((FrameworkElement)view);
    }

    // The reader's banner has no entry in the back stack: its state says for which day to open it, and when not to anymore.
    private void FollowCompletion(BridgeClient bridge, OpenPage page, ReaderPage reader) => reader.Model.PropertyChanged += (_, change) =>
    {
        if (change.PropertyName != nameof(reader.Model.CompletedDay) || bridge != _bridge || _texts is not { } texts) return;
        if (page.Banner is { } open) _ = CloseAsync(open);
        page.Banner = null;
        reader.ShowBanner(null);
        if (reader.Model.CompletedDay is not { } day) return;
        Task<BridgeScreen>? screen = null;
        var banner = new CompletionBanner(screenEvent => SendAsync(screen, screenEvent), texts);
        page.Banner = screen = bridge.OpenAsync<CompletionState>("completionBanner", day, banner.Model.Update, action =>
        {
            var done = action.Deserialize<CompletionAction>(BridgeJson.Options)!;
            if (done.Type == CompletionAction.Dismiss) _ = reader.Model.DismissCompletionAsync();
            else ShowCompletionNotice(done);
        }, message => AppLog.Write($"The study's banner didn't open: {message}"));
        reader.ShowBanner(banner);
    };

    private void ShowCompletionNotice(CompletionAction action)
    {
        if (_texts is { } texts && action.ToNotice(texts.Strings) is { } notice) showNotice(notice);
    }

    private static async void OpenLink(JsonElement action) =>
        await Browser.OpenAsync(action.Deserialize<LinkAction>(BridgeJson.Options)!.Url);

    private void ShowPhotoNotice(JsonElement action)
    {
        if (_texts is { } texts) showNotice(action.Deserialize<PhotoAction>(BridgeJson.Options)!.ToNotice(texts.Strings));
    }

    private void OpenPanel(BridgeClient bridge, RouteState route, AppTexts texts)
    {
        if (_pages.LastOrDefault(page => page.Page is ReaderPage)?.Page is not ReaderPage reader) return;
        Task<BridgeScreen>? screen = null;
        var panel = new VersePanel(screenEvent => SendAsync(screen, screenEvent), texts, Copy, () => ClosePanel());
        _panelScreen = screen = bridge.OpenAsync<VerseSelectionState>(
            "verseSelection",
            route.Id,
            panel.Model.Update,
            action => panel.Handle(action.Deserialize<VerseSelectionAction>(BridgeJson.Options)!),
            message => OnOpenFailed(bridge, route, message));
        _panel = panel;
        reader.ShowPanel(panel);
    }

    private void LeavePanel()
    {
        if (_panel is null) return;
        _panel = null;
        foreach (var page in _pages) (page.Page as ReaderPage)?.ShowPanel(null);
    }

    private void Copy(string text)
    {
        // Nothing says it was when it wasn't.
        if (Copying.TryCopy(text) && _texts is { } texts) showNotice(AppNotice.Success(texts.Strings.Get("verse_selection_copied_to_clipboard")));
    }

    private void OpenDialog(BridgeClient bridge, RouteState route, AppTexts texts)
    {
        var strings = texts.Strings;
        Task<BridgeScreen>? screen = null;
        Task Send(object screenEvent) => SendAsync(screen, screenEvent);
        void Fail(string message) => OnOpenFailed(bridge, route, message);
        void Show(RouteDialog dialog)
        {
            // A later state of the same screen has nothing new to ask.
            if (_overlay is not null) return;
            // One of an entry that left while its first state was on the way has nothing to ask anymore.
            if (_shown.Dialog != route) return;
            _overlay = dialog;
            dialogs.Show(dialog);
        }
        switch (route.Kind)
        {
            case RouteKind.ReaderAppearance:
                var appearance = new AppearanceMenu(strings, Send);
                screen = bridge.OpenAsync<AppearanceState>("readerAppearance", route.Id, appearance.Update, _ => { }, Fail);
                _overlay = appearance;
                appearance.ShowAt(ReaderInView?.AppearanceAnchor ?? pages);
                break;
            case RouteKind.VerseNote:
                var note = new VerseNoteDialog(texts, Send);
                screen = bridge.OpenAsync<VerseNoteState>("verseNote", route.Id, state =>
                {
                    note.Update(state);
                    Show(note);
                }, _ => { }, Fail);
                break;
            case RouteKind.ShareVerse:
                var share = new ShareDialog(strings, Send, text =>
                {
                    if (!WindowsShare.TryShow(window, strings.Get("share_verse_app_name"), data => data.SetText(text))) Copy(text);
                });
                screen = bridge.OpenAsync<ShareVerseState>(
                    "shareVerse",
                    route.Id,
                    share.Update,
                    action => share.Handle(action.Deserialize<ShareVerseAction>(BridgeJson.Options)!),
                    Fail);
                Show(share);
                break;
            case RouteKind.DeleteVersion:
                screen = bridge.OpenAsync<DeleteVersionState>("deleteVersion", route.Id, state =>
                {
                    // Asks again when a deletion failed.
                    if (_overlay is QuestionDialog question) question.SetBusy(state.IsDeleting);
                    else Show(new QuestionDialog(
                        strings.Get("delete_version_title"),
                        strings.Get("delete_version_message"),
                        strings.Get("delete_version_confirm"),
                        strings.Get("delete_version_cancel"),
                        () => Send(DialogEvents.Confirm),
                        () => Send(DialogEvents.Cancel)));
                }, _ => { }, Fail);
                break;
            case RouteKind.PendingBibleUpdates:
                var updates = new PendingUpdatesDialog(strings, Send);
                screen = bridge.OpenAsync<PendingUpdatesState>("pendingBibleUpdates", route.Id, state =>
                {
                    updates.Update(state);
                    // Only once there is something to offer: with nothing to update it closes itself.
                    if (state.Versions.Count > 0) Show(updates);
                }, _ => { }, Fail);
                break;
            case RouteKind.Theme:
                var contrast = new ContrastOptions(strings, Send);
                var coverAnimations = new CoverAnimationsSwitch(strings, Send);
                var theme = new ChoiceDialog<AppTheme>(
                    strings,
                    strings.Get("theme_selection_title"),
                    strings.Get("theme_selection_sync_description"),
                    option => strings.Get($"theme_selection_{option.ToString().ToLowerInvariant()}"),
                    PreferenceEvents.SelectTheme,
                    Send,
                    more: new StackPanel { Spacing = 20, Children = { contrast.View, coverAnimations } });
                screen = bridge.OpenAsync<ThemeState>("theme", route.Id, state =>
                {
                    var selected = state.Themes.ToList().FindIndex(option => option == state.Theme);
                    theme.Update(state.Themes, selected, state.IsSyncOn);
                    contrast.Update(state.Contrast);
                    coverAnimations.Update(state.IsCoverAnimationsOn);
                    if (selected >= 0) Show(theme);
                }, _ => { }, Fail);
                break;
            case RouteKind.Language:
                var language = new ChoiceDialog<string>(
                    strings,
                    strings.Get("app_language_title"),
                    strings.Get("app_language_sync_description"),
                    texts.LanguageName,
                    PreferenceEvents.SelectLanguage,
                    Send,
                    // The shared code closes it with the first language it hears, which the arrow keys would pick.
                    strings.Get("annotations_apply_range"));
                screen = bridge.OpenAsync<LanguageState>("language", route.Id, state =>
                {
                    language.Update(state.Locales, state.Locales.ToList().IndexOf(state.Locale), state.IsSyncOn);
                    Show(language);
                }, _ => { }, Fail);
                break;
            case RouteKind.Login:
                var login = new LoginDialog(strings, Send);
                screen = bridge.OpenAsync<LoginState>("login", route.Id, state =>
                {
                    login.Update(state);
                    Show(login);
                }, action => _ = login.OpenPageAsync(action.Deserialize<LoginAction>(BridgeJson.Options)!.Url), Fail);
                break;
            case RouteKind.LoginWarning:
                screen = bridge.OpenAsync<LoginWarningState>("loginWarning", route.Id, warning => Show(new QuestionDialog(
                    strings.Get("login_warning_title"),
                    warning.TextName is { } name ? strings.Get(name) : "",
                    strings.Get("login_warning_login"),
                    strings.Get("login_warning_dismiss"),
                    () => Send(DialogEvents.Confirm),
                    () => Send(DialogEvents.Cancel)) { DefaultButton = ContentDialogButton.Primary }), _ => { }, Fail);
                break;
            case RouteKind.LoginNudge:
                var nudge = new LoginNudgeDialog(strings, Send);
                screen = bridge.OpenAsync<LoginNudgeState>("loginNudge", route.Id, state =>
                {
                    nudge.Update(state);
                    Show(nudge);
                }, _ => { }, Fail);
                break;
            case RouteKind.Logout:
                var logout = new LogoutDialog(strings, Send);
                screen = bridge.OpenAsync<LogoutState>("logout", route.Id, logout.Update, action =>
                {
                    switch (action.Deserialize<LogoutAction>(BridgeJson.Options)?.Type)
                    {
                        case LogoutAction.SignedOut:
                            showNotice(AppNotice.Success(strings.Get("logout_success_message")));
                            break;
                        case LogoutAction.Error:
                            logout.ShowError();
                            break;
                    }
                }, Fail);
                Show(logout);
                break;
            case RouteKind.RenameDevice:
                var rename = new NameDialog(
                    strings.Get("rename_device_title"),
                    "",
                    strings.Get("rename_device_name_label"),
                    strings.Get("rename_device_save"),
                    strings.Get("rename_device_cancel"),
                    newName => Send(NameEvents.Save(newName)),
                    () => Send(NameEvents.Cancel));
                screen = bridge.OpenAsync<RenameDeviceState>("renameDevice", route.Id, state =>
                {
                    rename.Start(state.Name);
                    Show(rename);
                }, _ => showNotice(AppNotice.Error(strings.Get("rename_device_error"))), Fail);
                break;
            case RouteKind.EditName:
                var name = new NameDialog(
                    strings.Get("edit_profile_name_title"),
                    strings.Get("edit_profile_name_subtitle"),
                    strings.Get("edit_profile_name_placeholder"),
                    strings.Get("edit_profile_save"),
                    strings.Get("edit_profile_cancel"),
                    newName => Send(NameEvents.Save(newName)),
                    () => Send(NameEvents.Cancel),
                    LongestProfileName);
                screen = bridge.OpenAsync<EditNameState>("editName", route.Id, state =>
                {
                    if (!state.IsLoaded || _overlay is not null) return;
                    name.Start(state.Name ?? "");
                    Show(name);
                }, _ => showNotice(AppNotice.Success(strings.Get("edit_profile_name_updated"))), Fail);
                break;
            case RouteKind.Support:
                var support = new SupportDialog(texts, Send);
                screen = bridge.OpenAsync<SupportState>("support", route.Id, state =>
                {
                    support.Update(state);
                    Show(support);
                }, action => support.Handle(action.Deserialize<SupportAction>(BridgeJson.Options)!), Fail);
                break;
            case RouteKind.Watch:
                var watch = new WatchDialog(strings, Send);
                screen = bridge.OpenAsync<WatchState>("watch", route.Id, state =>
                {
                    watch.Update(state);
                    Show(watch);
                }, action => showNotice(AppNotice.Success(strings.Get(
                    "connect_watch_connected",
                    action.Deserialize<WatchAction>(BridgeJson.Options)!.DeviceName))), Fail);
                break;
            case RouteKind.MobileApp:
                var mobileApp = new MobileAppDialog(strings, Send);
                screen = bridge.OpenAsync<MobileAppState>("mobileApp", route.Id, state =>
                {
                    mobileApp.Update(state);
                    Show(mobileApp);
                }, OpenLink, Fail);
                break;
            case RouteKind.Donation:
                var donation = new DonationDialog(strings, Send);
                screen = bridge.OpenAsync<DonationState>("donation", route.Id, state =>
                {
                    donation.Update(state);
                    Show(donation);
                }, action => donation.Handle(action.Deserialize<DonationAction>(BridgeJson.Options)!), Fail);
                break;
            case RouteKind.PixQr:
                var pixQr = new PixQrDialog(strings, Send);
                screen = bridge.OpenAsync<PixQrState>("pixQr", route.Id, state =>
                {
                    pixQr.Update(state);
                    Show(pixQr);
                }, _ => { }, Fail);
                break;
            case RouteKind.DeleteColor:
                screen = bridge.OpenAsync<EmptyState>(
                    "deleteColor",
                    route.Id,
                    _ => Show(new DeleteColorDialog(strings, Send)),
                    action => showNotice(action.Deserialize<DeleteColorAction>(BridgeJson.Options)!.ToNotice(strings)),
                    Fail);
                break;
            case RouteKind.InAppUpdate:
                screen = bridge.OpenAsync<InAppUpdateState>("inAppUpdate", route.Id, update => Show(new QuestionDialog(
                    strings.Get("in_app_update_title"),
                    update.Version is { } version
                        ? $"{strings.Get("in_app_update_version", version)}\n\n{strings.Get("windows_update_description")}"
                        : strings.Get("windows_update_description"),
                    strings.Get("in_app_update_action"),
                    strings.Get("in_app_update_dismiss"),
                    () => Send(DialogEvents.Confirm),
                    () => Send(DialogEvents.Cancel)) { DefaultButton = ContentDialogButton.Primary }), _ => { }, Fail);
                break;
            case RouteKind.EditProfile:
                screen = bridge.OpenAsync<EmptyState>(
                    "editProfile",
                    route.Id,
                    _ => Show(new EditProfileDialog(strings, Send)),
                    _ => { },
                    Fail);
                break;
            case RouteKind.PhotoSource or RouteKind.ExpandedPhoto:
                var photo = new PhotoSourceDialog(strings, window, route.Kind == RouteKind.ExpandedPhoto, Send);
                screen = bridge.OpenAsync<PhotoSourceState>("photoSource", route.Id, state =>
                {
                    photo.Update(state);
                    Show(photo);
                }, action =>
                {
                    var answer = action.Deserialize<PhotoAction>(BridgeJson.Options)!;
                    // One refused is said in the dialog, which stays; one changed closes it.
                    if (answer.IsRefused) photo.ShowError(answer.Message);
                    else showNotice(answer.ToNotice(strings));
                }, Fail);
                break;
            case RouteKind.DeleteAccount:
                var deletion = new DeleteAccountDialog(strings, Send);
                screen = bridge.OpenAsync<DeleteAccountState>("deleteAccount", route.Id, deletion.Update, action =>
                {
                    switch (action.Deserialize<DeleteAccountAction>(BridgeJson.Options)?.Type)
                    {
                        case DeleteAccountAction.Deleted:
                            showNotice(AppNotice.Success(strings.Get("delete_account_success_message")));
                            break;
                        case DeleteAccountAction.Error:
                            deletion.ShowError();
                            break;
                    }
                }, Fail);
                Show(deletion);
                break;
            case RouteKind.EditPlanStartDate:
                var startDate = new StartDateDialog(strings, Send);
                screen = bridge.OpenAsync<StartDateState>("editPlanStartDate", route.Id, startDate.Update, _ => { }, Fail);
                Show(startDate);
                break;
            case RouteKind.DeleteAllProgress:
                var deleteProgress = new DeleteProgressDialog(strings, Send);
                screen = bridge.OpenAsync<DeleteProgressState>(
                    "deleteAllProgress",
                    route.Id,
                    deleteProgress.Update,
                    action =>
                    {
                        if (action.Deserialize<DialogAction>(BridgeJson.Options)?.Type == DialogAction.Error) deleteProgress.ShowError();
                    },
                    Fail);
                Show(deleteProgress);
                break;
            case RouteKind.DeleteNotes:
                screen = bridge.OpenAsync<EmptyState>("deleteNotes", route.Id, _ => Show(new QuestionDialog(
                    strings.Get("delete_notes_title"),
                    strings.Get("delete_notes_message"),
                    strings.Get("delete_notes_confirm"),
                    strings.Get("delete_notes_cancel"),
                    () => Send(DialogEvents.Confirm),
                    () => Send(DialogEvents.Cancel))), _ => { }, Fail);
                break;
            case RouteKind.Completion:
                var completion = new CompletionDialog(texts, Send);
                screen = bridge.OpenAsync<CompletionState>("completion", route.Id, state =>
                {
                    completion.Update(state);
                    if (state.Day is not null) Show(completion);
                }, action =>
                {
                    var notice = action.Deserialize<CompletionAction>(BridgeJson.Options)!;
                    if (notice.Message == CompletionMessage.OFFLINE) completion.Retry();
                    ShowCompletionNotice(notice);
                }, Fail);
                break;
            case RouteKind.BookFinale:
                var finale = new BookFinaleDialog(texts, bridge, Send);
                screen = bridge.OpenAsync<BookFinaleState>("bookFinale", route.Id, state =>
                {
                    finale.Update(state);
                    if (state.Loaded is not null) Show(finale);
                }, _ => { }, Fail);
                break;
            case RouteKind.ReadingReminder:
                var reminder = new ReadingReminderDialog(strings, Send);
                screen = bridge.OpenAsync<ReadingReminderState>("readingReminder", route.Id, state =>
                {
                    reminder.Update(state);
                    Show(reminder);
                }, action =>
                {
                    var asked = action.Deserialize<ReadingReminderAction>(BridgeJson.Options)!.Type;
                    if (asked == ReadingReminderAction.OpenSettings) _ = Browser.OpenNotificationSettingsAsync();
                }, Fail);
                break;
            case RouteKind.StudySuggestion:
                var suggestion = new StudySuggestionDialog(strings, Send);
                screen = bridge.OpenAsync<StudySuggestionState>("studySuggestion", route.Id, state =>
                {
                    if (state.IsEnabled is null) return;
                    suggestion.Update(state);
                    Show(suggestion);
                }, _ => { }, Fail);
                break;
            case RouteKind.ConnectionTrouble:
                var trouble = new ConnectionTroubleDialog(strings, Send);
                screen = bridge.OpenAsync<ConnectionTroubleState>("connectionTrouble", route.Id, state =>
                {
                    trouble.Update(state);
                    Show(trouble);
                }, action => _ = trouble.HandleAsync(action.Deserialize<ConnectionTroubleAction>(BridgeJson.Options)!), Fail);
                break;
            case RouteKind.ProLimit:
                screen = bridge.OpenAsync<ProLimitState>("proLimit", route.Id, limit => Show(new QuestionDialog(
                    strings.Get(limit.TextNames.Title),
                    strings.Get(limit.TextNames.Body),
                    strings.Get("paywall_teaser_subscribe"),
                    strings.Get(limit.TextNames.Dismiss),
                    () => Send(DialogEvents.Confirm),
                    () => Send(DialogEvents.Cancel)) { DefaultButton = ContentDialogButton.Primary }), _ => { }, Fail);
                break;
            case RouteKind.Congrats:
                screen = bridge.OpenAsync<EmptyState>("congrats", route.Id, _ => Show(new QuestionDialog(
                    strings.Get("congrats_title"),
                    strings.Get("congrats_message"),
                    strings.Get("congrats_button"),
                    cancel: null,
                    () => Send(DialogEvents.Confirm),
                    () => Send(DialogEvents.Cancel))), _ => { }, Fail);
                break;
            case RouteKind.AddNotesFreeWarning:
                screen = bridge.OpenAsync<NotesLimitState>("addNotesFreeWarning", route.Id, limit => Show(new QuestionDialog(
                    strings.Get("add_notes_free_warning_title"),
                    strings.Get(
                        limit.Type == NotesLimitType.DAY
                            ? "add_notes_free_warning_day_message"
                            : "add_notes_free_warning_verse_message",
                        limit.MaxFreeNotesAmount),
                    strings.Get("add_notes_free_warning_see_plans"),
                    strings.Get("add_notes_free_warning_cancel"),
                    () => Send(DialogEvents.Confirm),
                    () => Send(DialogEvents.Cancel)) { DefaultButton = ContentDialogButton.Primary }), _ => { }, Fail);
                break;
        }
        _dialogScreen = screen;
    }

    // What can't open leaves the stack, or it would stay over a screen with nothing to close it.
    private void OnOpenFailed(BridgeClient bridge, RouteState route, string message)
    {
        AppLog.Write($"A screen didn't open: {message}");
        if (bridge == _bridge) CloseRequested?.Invoke(route.Id);
    }

    /// <summary>Asks for the entry with this id to be taken off the back stack, wherever it is by now.</summary>
    public event Action<int>? CloseRequested;

    /// <summary>What a person did about a report of what the AI wrote.</summary>
    public event Action<AiReport, AiReportStep>? ReportTold;

    private void TellReport(AiReport report, AiReportStep step) => ReportTold?.Invoke(report, step);

    private void Leave(OpenPage page)
    {
        page.Page.Leave();
        _leaving.Remove(page.Route.Id);
        _pages.Remove(page);
        pages.Children.Remove(page.View);
    }

    private void LeaveOverlay()
    {
        _overlay?.Dismiss();
        _overlay = null;
    }

    /// <summary>Sends to a screen still opening once it has opened.</summary>
    internal static async Task SendAsync(Task<BridgeScreen>? screen, object screenEvent)
    {
        if (screen is not null) await (await screen).SendAsync(screenEvent);
    }

    private static void Close(ref Task<BridgeScreen>? screen)
    {
        if (screen is { } open) _ = CloseAsync(open);
        screen = null;
    }

    private static async Task CloseAsync(Task<BridgeScreen> screen) => await (await screen).DisposeAsync();

    private sealed class OpenPage(RouteState route, IRoutePage page, Task<BridgeScreen> screen, Task<BridgeScreen>? extra)
    {
        public RouteState Route { get; } = route;
        public IRoutePage Page { get; } = page;
        public FrameworkElement View { get; } = (FrameworkElement)page;
        public Task<BridgeScreen> Screen { get; } = screen;

        /// <summary>What a part of the page follows on its own.</summary>
        public Task<BridgeScreen>? Extra { get; } = extra;

        /// <summary>What the reader suggests once a day was read.</summary>
        public Task<BridgeScreen>? Banner { get; set; }

        /// <summary>What had the focus when another page covered it.</summary>
        public Control? Focused { get; set; }
    }
}
