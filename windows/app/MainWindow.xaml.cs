using System.Globalization;
using System.Text.Json;
using BiblePlanner.App.Audio;
using BiblePlanner.App.Connection;
using BiblePlanner.App.Dialogs;
using BiblePlanner.App.Downloads;
using BiblePlanner.App.EditProfile;
using BiblePlanner.App.Profile;
using BiblePlanner.App.Reminders;
using BiblePlanner.App.Studies;
using BiblePlanner.Client.App;
using BiblePlanner.Client.Audio;
using BiblePlanner.Client.Books;
using BiblePlanner.Client.Episodes;
using BiblePlanner.Client.Bridge;
using BiblePlanner.Client.Connection;
using BiblePlanner.Client.Dialogs;
using BiblePlanner.Client.Downloads;
using BiblePlanner.Client.Listening;
using BiblePlanner.Client.Localization;
using BiblePlanner.Client.Navigation;
using BiblePlanner.Client.Profile;
using BiblePlanner.Client.ReadingPlan;
using BiblePlanner.Client.Reminders;
using BiblePlanner.Client.Store;
using BiblePlanner.Client.Studies;
using Microsoft.UI.Windowing;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Input;
using Microsoft.Windows.AppLifecycle;
using Windows.Graphics;
using Windows.System;
using WinRT.Interop;

namespace BiblePlanner.App;

public sealed partial class MainWindow : Window
{
    // Far longer than a cold start takes, so only a process that hangs meets it.
    private static readonly TimeSpan StartTimeout = TimeSpan.FromSeconds(60);
    private static readonly TimeSpan NoticeTime = TimeSpan.FromSeconds(5);
    private static readonly TimeSpan LastLaunchTime = TimeSpan.FromMilliseconds(200);
    private const double NoticeMargin = 24;
    private readonly DispatcherTimer _noticeTimer = new() { Interval = NoticeTime };
    private readonly WindowPlace _place;
    private readonly NoticePlace _studiesPlace;
    private readonly RouteHost _routes;
    private readonly DialogQueue _dialogs;
    // What stands for an account without a photo, and for no account.
    private readonly IconElement _profileIcon;
    private AppStrings _strings = new(DeviceLocale());
    private BridgeClient? _bridge;
    private BridgeProcess? _process;
    // The end of the process an update stopped, with what it still saves.
    private Task _lastSaves = Task.CompletedTask;
    private bool _isDownloadingUpdate;
    private BridgeScreen? _planScreen;
    private BridgeScreen? _navigationScreen;
    // Opened once the plan is there, so starting the app doesn't wait for them: the books with their tab.
    private Task<BridgeScreen>? _booksScreen;
    private Task<BridgeScreen>? _episodesScreen;
    private Task<BridgeScreen>? _episodeBarScreen;
    private Task<BridgeScreen>? _profileScreen;
    private Task<BridgeScreen>? _studiesScreen;
    private Task<BridgeScreen>? _miniPlayerScreen;
    private Task<BridgeScreen>? _audioScreen;
    private Task<BridgeScreen>? _storeScreen;
    private readonly WindowsAudio _audio;
    private Task<BridgeScreen>? _remindersScreen;
    private Task<BridgeScreen>? _downloadsScreen;
    private readonly TaskbarProgress _taskbar;
    private Task<BridgeScreen>? _connectionScreen;
    // None in an automated run or on another data folder.
    private readonly ReminderNotifications? _notifications;
    private RemindersState? _reminders;
    private AppTexts? _texts;
    // What was pressed in the notifications, until there is a process to tell it to.
    private readonly PressedNotifications _pressed = new();
    private Task _answering = Task.CompletedTask;
    private bool _wasAllowed;
    private Control? _focusedBeforePage;
    private bool _isClosing;
    private bool _isWantedAgain;
    private bool? _isForeground;
    private bool _wasBehind;

    public MainWindow()
    {
        InitializeComponent();
        ExtendsContentIntoTitleBar = true;
        SetTitleBar(AppTitleBar);
        AppWindow.SetIcon("Assets/AppIcon.ico");
        _place = new WindowPlace(AppWindow, TestArea);
        _dialogs = new DialogQueue(Root);
        _routes = new RouteHost(
            PageHost,
            _dialogs,
            WindowNative.GetWindowHandle(this),
            OnPageChanged,
            ShowNotice,
            SetFullScreen);
        _studiesPlace = new NoticePlace(
            PageHost,
            BackgroundStudies,
            PageUnderStudies,
            () => _routes.CoveredHeight,
            () => BackgroundStudies.Model.Studies.Count > 0);
        _studiesPlace.HeightChanged += PlaceNotice;
        BackgroundStudies.Model.Studies.CollectionChanged += (_, _) => _studiesPlace.Refresh();
        _routes.CloseRequested += route => _ = _navigationScreen?.SendAsync(NavigationEvents.Close(route));
        _routes.ReportTold += (report, step) =>
            _ = _navigationScreen?.SendAsync(NavigationEvents.ReportAiContent(report.Source, step));
        // Once the bar is gone, so nothing takes it from there.
        Action focusView = () => DispatcherQueue.TryEnqueue(FocusView);
        MiniPlayer.FocusLost += focusView;
        EpisodeBar.FocusLost += focusView;
        _noticeTimer.Tick += (_, _) => CloseNotice();
        _profileIcon = ProfileItem.Icon;
        ProfilePage.Model.PropertyChanged += (_, change) =>
        {
            if (change.PropertyName == nameof(ProfileModel.PhotoUrl)) ShowProfilePhoto();
        };
        AddBackKeys();
        ApplyStrings();
        Root.Loaded += OnLoaded;
        _audio = new WindowsAudio(
            audioEvent => RouteHost.SendAsync(_audioScreen, audioEvent),
            DispatcherQueue,
            isSilent: TestArea is not null);
        _notifications = ReminderNotifications.Current;
        _taskbar = new TaskbarProgress(WindowNative.GetWindowHandle(this));
        Activated += OnActivated;
        AppWindow.Changed += OnWindowChanged;
        AppWindow.Closing += OnClosing;
    }

    /// <summary>
    /// The work area (x,y,width,height in physical pixels) an automated run stays in, from BIBLE_PLANNER_TEST_AREA.
    /// </summary>
    public static RectInt32? TestArea { get; } = ReadTestArea();

    /// <summary>The app was opened again: brings the window back, once more after one that was closing.</summary>
    public void ShowAgain()
    {
        if (_isClosing)
        {
            _isWantedAgain = true;
            return;
        }
        if (IsMinimized) ((OverlappedPresenter)AppWindow.Presenter).Restore();
        Present();
        // Activating is not enough from behind another program. The one that was just opened passed on its right to (Program.cs).
        if (TestArea is null) ForegroundWindow.Show(WindowNative.GetWindowHandle(this));
    }

    // An automated run must not take the focus from what the person is doing.
    public void Present()
    {
        _place.Present();
        if (TestArea is null) Activate();
        else AppWindow.Show(activateWindow: false);
    }

    private async void OnLoaded(object sender, RoutedEventArgs e) => await StartAsync();

    private async Task StartAsync()
    {
        StoppedPanel.Visibility = Visibility.Collapsed;
        InstallingText.Visibility = Visibility.Collapsed;
        Loading.IsActive = true;
        BridgeClient? bridge = null;
        try
        {
            _process = BridgeProcess.Start(BridgeRuntime.Find(AppContext.BaseDirectory), AppLog.PathOf("bridge.log"), WindowsProxy.Find());
            bridge = new BridgeClient(
                _process,
                action => DispatcherQueue.TryEnqueue(() => action()));
            _bridge = bridge;
            bridge.Stopped += async exception =>
            {
                AppLog.Write(exception.ToString());
                // Before its end is asked for. When the process is what ended, it told its own failure.
                await bridge.ReportFailureAsync(exception);
                await ShowStoppedAsync(bridge);
            };
            bridge.Failed += message => AppLog.Write($"The bridge refused a request: {message}");
            await bridge.StartAsync().WaitAsync(StartTimeout);
            // Without either of its two screens there is nothing to show.
            void OnOpenFailed(string message) => _ = ShowStoppedAsync(bridge);
            var plan = PlanPage.Connect(SendToPlanAsync);
            var (hasTexts, isPlanLoaded) = (false, false);
            // The shared code ignores a tap on a plan it is still loading, and the page draws nothing without its texts.
            void ShowWhenReady()
            {
                if (!hasTexts || !isPlanLoaded) return;
                Loading.IsActive = false;
                Navigation.Visibility = Visibility.Visible;
            }
            // Before any page, whose failures need it.
            OpenConnection(bridge);
            _routes.Connect(bridge);
            await bridge.OpenAsync<AppState>("app", null, state =>
            {
                ApplyAppState(state);
                hasTexts = true;
                ShowWhenReady();
            }, _ => { }, OnOpenFailed);
            // Before the plan, so a day opened from it has somewhere to show.
            _navigationScreen = await bridge.OpenAsync<NavigationState>("navigation", null, _routes.Update, _ => { }, OnOpenFailed);
            _planScreen = await bridge.OpenAsync<ReadingPlanState>("readingPlan", null, state =>
            {
                plan.Update(state);
                isPlanLoaded = state.Loaded is not null;
                ShowWhenReady();
            }, ShowPlanAction, OnOpenFailed);
            // After a restart, the tab that was open.
            ShowTab();
            TellTab(NavigationEvents.ShowTab);
            // Its tab has the account's photo in the menu, whichever is open.
            OpenProfile();
            BackgroundStudies.Model.Connect(screenEvent => RouteHost.SendAsync(_studiesScreen, screenEvent));
            _studiesScreen = bridge.OpenAsync<BackgroundStudiesState>(
                "backgroundStudies",
                null,
                BackgroundStudies.Model.Update,
                _ => { },
                message => AppLog.Write($"The studies' notice didn't open: {message}"));
            MiniPlayer.Model.Connect(screenEvent => RouteHost.SendAsync(_miniPlayerScreen, screenEvent));
            _miniPlayerScreen = bridge.OpenAsync<MiniPlayerState>(
                "miniPlayer",
                null,
                MiniPlayer.Model.Update,
                ShowMiniPlayerAction,
                message => AppLog.Write($"The player's bar didn't open: {message}"));
            EpisodeBar.Model.Connect(screenEvent => RouteHost.SendAsync(_episodeBarScreen, screenEvent));
            _episodeBarScreen = bridge.OpenAsync<EpisodeBarState>(
                "episodeBar",
                null,
                EpisodeBar.Model.Update,
                _ => { },
                message => AppLog.Write($"The episode's bar didn't open: {message}"));
            _audioScreen = bridge.OpenAsync<EmptyState>(
                "audio",
                null,
                _ => { },
                command =>
                {
                    // One closing goes on saving for a moment, with the voice already silent.
                    if (!_isClosing) _audio.Handle(command.Deserialize<AudioCommand>(BridgeJson.Options)!);
                },
                message => AppLog.Write($"The audio didn't open: {message}"));
            _storeScreen = bridge.OpenAsync<EmptyState>(
                "store",
                null,
                _ => { },
                request => _ = AnswerStoreAsync(request.Deserialize<StoreRequest>(BridgeJson.Options)!),
                message => AppLog.Write($"The Microsoft Store can't be asked for anything: {message}"));
            OpenDownloads(bridge);
            OpenReminders(bridge);
            await UpdateForegroundAsync();
        }
        catch (Exception exception)
        {
            AppLog.Write(exception.ToString());
            if (bridge is not null) await bridge.ReportFailureAsync(exception);
            await ShowStoppedAsync(bridge);
        }
    }

    private async Task AnswerStoreAsync(StoreRequest request)
    {
        // Its window is hidden, so nothing may come up over it, and the process that asked is ending.
        if (_isClosing) return;
        // The process that asked: one started meanwhile counts its requests from 1 again.
        var screen = _storeScreen;
        try
        {
            switch (request.Type)
            {
                case StoreRequest.Update:
                    await DownloadUpdateAsync(screen, request.Id);
                    return;
                case StoreRequest.Install:
                    await InstallUpdateAsync();
                    return;
            }
            // The Store's dialog would take the focus an automated run must leave alone.
            var answer = request.Type == StoreRequest.Review && TestArea is not null
                ? StoreAnswers.Review(request.Id, wasShown: false)
                : await MicrosoftStore.AnswerAsync(WindowNative.GetWindowHandle(this), request);
            await RouteHost.SendAsync(screen, answer);
        }
        catch (Exception exception)
        {
            AppLog.Write($"The Microsoft Store's answer didn't reach the shared code: {exception.Message}");
        }
    }

    // What it downloads waits for the shared code to say when to install it, since that closes the app.
    private async Task DownloadUpdateAsync(Task<BridgeScreen>? screen, int request)
    {
        // Asked by a process that started meanwhile, while the update the one before asked for is still on its way.
        if (_isDownloadingUpdate)
        {
            await RouteHost.SendAsync(screen, StoreAnswers.Update(request, StoreUpdateDownload.Declined));
            return;
        }
        _isDownloadingUpdate = true;
        ProfilePage.Model.UpdateStep = StoreUpdateStep.Downloading;
        var download = await MicrosoftStore.DownloadUpdateAsync(WindowNative.GetWindowHandle(this));
        _isDownloadingUpdate = false;
        var isWaiting = download == StoreUpdateDownload.Downloaded && screen == _storeScreen;
        ProfilePage.Model.UpdateStep = isWaiting ? StoreUpdateStep.Waiting : StoreUpdateStep.None;
        if (download == StoreUpdateDownload.Failed && !_isClosing)
            ShowNotice(AppNotice.Error(_strings.Get("in_app_update_download_failed")));
        await RouteHost.SendAsync(screen, StoreAnswers.Update(request, download));
    }

    // Windows closes the app to install and may not wait for the shared code's process, so everything is saved first, as
    // when the window closes. Whoever declines the install, which Windows asks about, starts over from the main screen.
    private async Task InstallUpdateAsync()
    {
        var bridge = _bridge;
        if (_process is { } process) process.SkipsClassArchive = true;
        ForgetBridge();
        StoppedPanel.Visibility = Visibility.Collapsed;
        Navigation.Visibility = Visibility.Collapsed;
        Loading.IsActive = true;
        InstallingText.Visibility = Visibility.Visible;
        _lastSaves = bridge?.DisposeAsync().AsTask() ?? Task.CompletedTask;
        await _lastSaves;
        if (_notifications is { } notifications) await notifications.WhenPlannedAsync();
        // Only now: the process went on answering until its end.
        _pressed.TakeBack();
        await AnswerWithoutWindowAsync(() => !_isClosing && _bridge is null);
        // The window was closed meanwhile, so the app is ending, or was opened again since and has a process of its own.
        if (_isClosing || _bridge is not null) return;
        AppRestart.Register();
        var hasFailed = await MicrosoftStore.InstallUpdateAsync(WindowNative.GetWindowHandle(this));
        if (_isClosing || _bridge is not null) return;
        await StartAsync();
        if (hasFailed) ShowNotice(AppNotice.Error(_strings.Get("windows_update_install_failed")));
    }

    /// <summary>Does what was pressed in a notification, now or once the shared code is there.</summary>
    public void Press(NotificationLink link)
    {
        _pressed.Add(link);
        SendPressed();
    }

    private void OpenDownloads(BridgeClient bridge) => _downloadsScreen = bridge.OpenAsync<DownloadsState>(
        "downloads",
        null,
        state =>
        {
            // One left behind may still have a step on its way.
            if (bridge == _bridge) _taskbar.Show(state.Progress);
        },
        json =>
        {
            var action = json.Deserialize<DownloadsAction>(BridgeJson.Options)!;
            if (_texts is not { } texts) return;
            // One closing has its window hidden already.
            var isInView = !_wasBehind && !_isClosing && _routes.Shows(action, texts);
            DownloadNotifications.Handle(action, texts, isInView);
        },
        message => AppLog.Write($"The downloads didn't open: {message}"));

    private void OpenReminders(BridgeClient bridge)
    {
        // It stopped while the other screens opened, and nobody would hear what is told to it.
        if (bridge != _bridge) return;
        _remindersScreen = bridge.OpenAsync<RemindersState>("reminders", null, state =>
        {
            _reminders = state;
            PlanReminders();
        }, action =>
        {
            if (RemindersAction.AnsweredBy(action) is { } answered) _pressed.Answer(answered);
        }, message => AppLog.Write($"The reminders didn't open: {message}"));
        _wasAllowed = _notifications?.IsAllowed ?? true;
        _ = RouteHost.SendAsync(_remindersScreen, ReminderEvents.SetAllowed(_wasAllowed));
        SendPressed();
    }

    private void SendPressed()
    {
        // One closing has a process that no longer listens, so the next one is told.
        if (_remindersScreen is null || _isClosing) return;
        foreach (var link in _pressed.Send())
        {
            _ = link switch
            {
                ReminderLink reminder => RouteHost.SendAsync(_remindersScreen, ReminderEvents.Press(reminder)),
                DownloadLink download => RouteHost.SendAsync(_downloadsScreen, DownloadsEvents.Open(download)),
                _ => Task.CompletedTask,
            };
        }
    }

    // The buttons still to be answered when the window has no process to tell and is going away.
    private Task AnswerWithoutWindowAsync(Func<bool> goesOn) => _answering = AnswerAfterAsync(_answering, goesOn);

    // One after the other, since two processes would write to the same data.
    private async Task AnswerAfterAsync(Task last, Func<bool> goesOn)
    {
        await last;
        while (goesOn() && _pressed.TakeWindowless() is { Count: > 0 } answers) await WindowlessAnswers.SendAsync(answers);
    }

    // Again in another language, which the ones already planned were not written in.
    private void PlanReminders()
    {
        if (_reminders is not { } reminders || _texts is not { } texts) return;
        _notifications?.Plan(reminders, texts);
    }

    // Windows doesn't tell when notifications are turned on or off, which is done in its settings, so it is asked on return.
    private async void OnActivated(object sender, WindowActivatedEventArgs args)
    {
        var isReturn = _wasBehind && args.WindowActivationState != WindowActivationState.Deactivated;
        _wasBehind = args.WindowActivationState == WindowActivationState.Deactivated;
        // From the browser, where the subscription is paid for.
        if (isReturn && _bridge is { } bridge) await bridge.SetReturnedAsync();
        if (isReturn) Connections.Return();
        if (args.WindowActivationState == WindowActivationState.Deactivated || _remindersScreen is null) return;
        var isAllowed = _notifications?.IsAllowed ?? true;
        if (isAllowed != _wasAllowed) await RouteHost.SendAsync(_remindersScreen, ReminderEvents.SetAllowed(isAllowed));
        _wasAllowed = isAllowed;
        await _routes.ResumeAsync();
    }

    private Task SendToPlanAsync(object screenEvent) => _planScreen?.SendAsync(screenEvent) ?? Task.CompletedTask;

    private void ShowPlanAction(JsonElement json)
    {
        if (json.Deserialize<ReadingPlanAction>(BridgeJson.Options)?.Type == ReadingPlanAction.NoProgressToDelete)
        {
            ShowNotice(AppNotice.Information(_strings.Get("reading_plan_no_progress_to_delete_message")));
        }
    }

    // The notice of an outage and of a lost session, and what tells each page's failure when to try again.
    private void OpenConnection(BridgeClient bridge)
    {
        var center = new ConnectionCenter(screenEvent => RouteHost.SendAsync(_connectionScreen, screenEvent));
        center.UpdateTexts(_strings);
        center.PropertyChanged += (_, _) => ShowConnectionNotice(center);
        _connectionScreen = bridge.OpenAsync<ConnectionState>(
            "connection",
            null,
            center.Update,
            action => center.Handle(action.Deserialize<ConnectionAction>(BridgeJson.Options)!),
            message => AppLog.Write($"The connection's notice didn't open: {message}"));
        Connections.Connect(center);
    }

    private void ShowConnectionNotice(ConnectionCenter center)
    {
        ConnectionNotice.Message = center.NoticeText;
        ConnectionNoticeButton.Content = center.NoticeButton;
        ConnectionNotice.IsOpen = center.NoticeText != "";
    }

    private void OnConnectionNoticeClick(object sender, RoutedEventArgs e) => _ = Connections.Center?.ActOnNoticeAsync();

    private void ShowMiniPlayerAction(JsonElement json)
    {
        if (json.Deserialize<MiniPlayerAction>(BridgeJson.Options)?.Type == MiniPlayerAction.SleepTimerEnded)
        {
            ShowNotice(AppNotice.Information(_strings.Get("read_listening_sleep_timer_ended")));
        }
    }

    private void OnPageChanged(bool hasPage)
    {
        MiniPlayer.Model.Cover(_routes.IsPlayerInView);
        if (hasPage) _focusedBeforePage ??= FocusManager.GetFocusedElement(Root.XamlRoot) as Control;
        ShowTab();
        AppTitleBar.IsBackButtonVisible = hasPage;
        if (hasPage) return;
        // Back where the page was opened from, instead of at the top of the window.
        Navigation.UpdateLayout();
        // Unless it went away meanwhile, like a bar whose audio was stopped from the page.
        if (_focusedBeforePage is { } before && !before.Focus(FocusState.Programmatic)) FocusView();
        _focusedBeforePage = null;
    }

    // The page has the whole screen, with nothing of the app around it.
    private void SetFullScreen(bool isOn)
    {
        _place.SetFullScreen(isOn);
        AppTitleBar.Visibility = BiblePlanner.App.Visible.WhenNot(isOn);
        Navigation.IsPaneVisible = !isOn;
    }

    // Null for the video on the whole screen, and for the photo being cut, whose buttons are at the bottom.
    private FrameworkElement? PageUnderStudies()
    {
        if (!Navigation.IsPaneVisible || _routes.PageInView is CropPhotoPage) return null;
        return _routes.PageInView ?? SelectedTab switch
        {
            MainTab.Books => BooksPage,
            MainTab.Episodes => EpisodesPage,
            MainTab.Profile => ProfilePage,
            _ => PlanPage,
        };
    }

    private MainTab SelectedTab =>
        ReferenceEquals(Navigation.SelectedItem, BooksItem) ? MainTab.Books
        : ReferenceEquals(Navigation.SelectedItem, EpisodesItem) ? MainTab.Episodes
        : ReferenceEquals(Navigation.SelectedItem, ProfileItem) ? MainTab.Profile
        : MainTab.Plans;

    private void ShowTab()
    {
        var tab = SelectedTab;
        var isBooks = tab == MainTab.Books;
        var isEpisodes = tab == MainTab.Episodes;
        var isProfile = tab == MainTab.Profile;
        var hasPage = PageHost.Children.Count > 0;
        PlanPage.Visibility = BiblePlanner.App.Visible.When(!isBooks && !isEpisodes && !isProfile && !hasPage);
        EpisodesPage.Visibility = BiblePlanner.App.Visible.When(isEpisodes && !hasPage);
        BooksPage.Visibility = BiblePlanner.App.Visible.When(isBooks && !hasPage);
        ProfilePage.Visibility = BiblePlanner.App.Visible.When(isProfile && !hasPage);
        if (isBooks) OpenBooks();
        if (isEpisodes) OpenEpisodes();
        if (isProfile) OpenProfile();
        Connections.MoveViews();
    }

    // The text of the page in view, if it has a long one, or its first control.
    private void FocusView()
    {
        if (_routes.FocusText()) return;
        UIElement view = PageHost.Children.Count > 0
            ? PageHost
            : new UIElement[] { PlanPage, BooksPage, EpisodesPage, ProfilePage }.First(tab => tab.Visibility == Visibility.Visible);
        (FocusManager.FindFirstFocusableElement(view) as Control)?.Focus(FocusState.Programmatic);
    }

    private void OpenProfile()
    {
        if (_bridge is not { } bridge || _profileScreen is not null) return;
        _profileScreen = OpenTab<ProfileState>(
            bridge,
            "profile",
            send => ProfilePage.Connect(send).Update,
            action => ProfilePage.Handle(action.Deserialize<ProfileAction>(BridgeJson.Options)!));
    }

    private void OpenBooks()
    {
        if (_bridge is not { } bridge || _booksScreen is not null) return;
        _booksScreen = OpenTab<BooksState>(
            bridge,
            "books",
            send => BooksPage.Connect(bridge, send).Update,
            action => BooksPage.Handle(action.Deserialize<BooksAction>(BridgeJson.Options)!));
    }

    private void OpenEpisodes()
    {
        if (_bridge is not { } bridge || _episodesScreen is not null) return;
        _episodesScreen = OpenTab<EpisodesState>(
            bridge,
            "episodes",
            send => EpisodesPage.Connect(bridge, send).Update,
            action => EpisodesPage.Handle(action.Deserialize<EpisodeNotice>(BridgeJson.Options)!));
    }

    // The page sends its events to the screen once that has opened.
    private Task<BridgeScreen> OpenTab<TState>(
        BridgeClient bridge,
        string name,
        Func<Func<object, Task>, Action<TState>> connect,
        Action<JsonElement> onAction)
    {
        Task<BridgeScreen>? screen = null;
        var update = connect(screenEvent => RouteHost.SendAsync(screen, screenEvent));
        // Without its screen the tab would load forever, so the app offers to start over.
        return screen = bridge.OpenAsync(name, null, update, onAction, message => _ = ShowStoppedAsync(bridge));
    }

    private async void ShowProfilePhoto()
    {
        var address = ProfilePage.Model.PhotoUrl;
        var photo = await PhotoLoader.LoadAsync(address);
        // Another one took its place while it was read.
        if (address != ProfilePage.Model.PhotoUrl) return;
        if (photo is null)
        {
            ProfileItem.Icon = _profileIcon;
            return;
        }
        var icon = PhotoIcon.Create(photo);
        photo.ImageFailed += (_, _) =>
        {
            if (ProfileItem.Icon == icon) ProfileItem.Icon = _profileIcon;
        };
        ProfileItem.Icon = icon;
    }

    private void ShowNotice(AppNotice notice)
    {
        CloseNotice();
        Notice.Message = notice.Text;
        Notice.Severity = notice.Kind switch
        {
            NoticeKind.Error => InfoBarSeverity.Error,
            NoticeKind.Success => InfoBarSeverity.Success,
            _ => InfoBarSeverity.Informational,
        };
        PlaceNotice();
        Notice.IsOpen = true;
        _noticeTimer.Start();
    }

    // Over what the page suggests at its bottom, which the notice may be about, and over the studies'.
    private void PlaceNotice() => Notice.Margin = ConnectionNotice.Margin = new Thickness(
        NoticeMargin,
        NoticeMargin,
        NoticeMargin,
        Math.Max(NoticeMargin + _routes.BannerHeight, _studiesPlace.Height));

    private void CloseNotice()
    {
        _noticeTimer.Stop();
        Notice.IsOpen = false;
    }

    private void AddBackKeys()
    {
        KeyboardAccelerator[] keys =
        [
            new() { Key = VirtualKey.Left, Modifiers = VirtualKeyModifiers.Menu },
            new() { Key = VirtualKey.GoBack },
        ];
        foreach (var key in keys)
        {
            key.Invoked += (_, args) => args.Handled = _routes.GoBack();
            Root.KeyboardAccelerators.Add(key);
        }
        // Closes what is beside the text, never the page itself; a dialog and a menu take it first.
        var escape = new KeyboardAccelerator { Key = VirtualKey.Escape };
        escape.Invoked += (_, args) => args.Handled = _routes.ClosePanel();
        Root.KeyboardAccelerators.Add(escape);
        // Or the window would show the keys as a tooltip.
        Root.KeyboardAcceleratorPlacementMode = KeyboardAcceleratorPlacementMode.Hidden;
        // Also when a control under the pointer (a text box, a list) already handled the press.
        Root.AddHandler(
            UIElement.PointerPressedEvent,
            new PointerEventHandler((_, args) =>
            {
                if (args.GetCurrentPoint(Root).Properties.IsXButton1Pressed) args.Handled = _routes.GoBack();
            }),
            handledEventsToo: true);
    }

    private void OnBackRequested(TitleBar sender, object args) => _routes.GoBack();

    // Also for the tab already picked, which is the way back to it from its pages.
    private void OnMenuItemInvoked(NavigationView sender, NavigationViewItemInvokedEventArgs args)
    {
        TellTab(NavigationEvents.ClickTab);
        _routes.GoToMainScreen();
    }

    private void OnTabChanged(NavigationView sender, NavigationViewSelectionChangedEventArgs args)
    {
        _routes.GoToMainScreen();
        ShowTab();
        TellTab(NavigationEvents.ShowTab);
    }

    private void TellTab(Func<MainTab, object> toEvent) => _ = _navigationScreen?.SendAsync(toEvent(SelectedTab));

    /// <summary>Hands the failure that is ending the app to the shared code's process, which outlives it.</summary>
    public void ReportCrash(Exception exception, string? details = null)
    {
        if (_bridge is not { } bridge) return;
        // The app ends when this returns, so it waits.
        bridge.ReportFailureAsync(exception, details).Wait();
    }

    private void ApplyAppState(AppState state)
    {
        Root.RequestedTheme = state.Theme switch
        {
            AppTheme.LIGHT => ElementTheme.Light,
            AppTheme.DARK => ElementTheme.Dark,
            _ => ElementTheme.Default,
        };
        ContrastColors.Apply(state.Contrast);
        // The caption buttons are the system's, which follow Windows' theme unless told the app's.
        AppWindow.TitleBar.PreferredTheme = state.Theme switch
        {
            AppTheme.LIGHT => TitleBarTheme.Light,
            AppTheme.DARK => TitleBarTheme.Dark,
            _ => TitleBarTheme.UseDefaultAppMode,
        };
        // Reading the texts again takes parsing every file, which a change of theme alone doesn't need.
        if (state.Locale != _strings.Culture.Name)
        {
            _strings = new AppStrings(state.Locale);
            ApplyStrings();
        }
        var texts = new AppTexts(_strings, state);
        PlanPage.ApplyTexts(texts);
        BooksPage.ApplyTexts(texts);
        EpisodesPage.ApplyTexts(texts);
        EpisodeBar.ApplyTexts(texts);
        ProfilePage.ApplyTexts(texts);
        MiniPlayer.ApplyTexts(texts);
        _dialogs.ApplyTheme();
        _routes.ApplyTexts(texts);
        _texts = texts;
        PlanReminders();
    }

    private void ApplyStrings()
    {
        PlansItem.Content = _strings.Get("main_plans");
        BooksItem.Content = _strings.Get("main_books");
        EpisodesItem.Content = _strings.Get("main_episodes");
        ProfileItem.Content = _strings.Get("main_profile");
        BackgroundStudies.Model.UpdateTexts(_strings);
        Connections.Center?.UpdateTexts(_strings);
        StoppedTitle.Text = _strings.Get("windows_bridge_stopped_title");
        StoppedMessage.Text = _strings.Get("windows_bridge_stopped_message");
        RetryButton.Content = _strings.Get("windows_try_again");
        InstallingText.Text = _strings.Get("windows_update_installing");
        AutomationProperties.SetName(Loading, _strings.Get("windows_loading"));
    }

    private async Task ShowStoppedAsync(BridgeClient? bridge)
    {
        // A failed start may be told twice, by the exception and by the end of the process.
        if (_isClosing || bridge != _bridge) return;
        ForgetBridge();
        // Not before the old process is gone: two of them would write to the same files.
        RetryButton.IsEnabled = false;
        Loading.IsActive = false;
        Navigation.Visibility = Visibility.Collapsed;
        StoppedPanel.Visibility = Visibility.Visible;
        if (bridge is not null) await bridge.DisposeAsync();
        // What it didn't answer until its end is told to the next one.
        _pressed.TakeBack();
        RetryButton.IsEnabled = true;
    }

    private async void OnRetry(object sender, RoutedEventArgs e) => await StartAsync();

    // Behind another window the app is still on screen, so only a minimized one goes to the background.
    private async void OnWindowChanged(AppWindow sender, AppWindowChangedEventArgs args)
    {
        if (args.DidPresenterChange || args.DidSizeChange || args.DidVisibilityChange) await UpdateForegroundAsync();
    }

    private bool IsMinimized => AppWindow.Presenter is OverlappedPresenter { State: OverlappedPresenterState.Minimized };

    private async Task UpdateForegroundAsync()
    {
        var isForeground = !IsMinimized;
        if (_bridge is not { } bridge || _planScreen is null || isForeground == _isForeground) return;
        _isForeground = isForeground;
        await bridge.SetForegroundAsync(isForeground);
    }

    private async void OnClosing(AppWindow sender, AppWindowClosingEventArgs args)
    {
        _place.Save();
        if (_isClosing || (_bridge is null && _notifications is null && _lastSaves.IsCompleted)) return;
        _isClosing = true;
        // The window goes at once, and the app after it, once the shared code saved what was on screen.
        args.Cancel = true;
        sender.Hide();
        _audio.Stop();
        if (_bridge is { } bridge) await bridge.DisposeAsync();
        await _lastSaves;
        // Or a plan cut halfway would leave days without their reminder, also after the process stopped by itself.
        if (_notifications is { } notifications) await notifications.WhenPlannedAsync();
        await DownloadNotifications.WhenShownAsync();
        // A reminder's button pressed since, or with the process stopped, which needs no window.
        _pressed.TakeBack();
        await AnswerWithoutWindowAsync(() => !_isWantedAgain);
        // From here on another launch opens a copy of its own. One handed over right before is still on its way to this thread.
        var instance = AppInstance.GetCurrent();
        var key = instance.Key;
        if (!_isWantedAgain)
        {
            instance.UnregisterKey();
            await Task.Delay(LastLaunchTime);
            await AnswerWithoutWindowAsync(() => !_isWantedAgain);
        }
        if (!_isWantedAgain || !AppInstance.FindOrRegisterForKey(key).IsCurrent)
        {
            Close();
            return;
        }
        (_isWantedAgain, _isClosing) = (false, false);
        ForgetBridge();
        Navigation.Visibility = Visibility.Collapsed;
        Present();
        await StartAsync();
    }

    // Without telling the process, which is gone or going.
    private void ForgetBridge()
    {
        (_bridge, _process, _planScreen, _navigationScreen, _isForeground) = (null, null, null, null, null);
        (_booksScreen, _episodesScreen, _profileScreen) = (null, null, null);
        (_studiesScreen, _miniPlayerScreen, _episodeBarScreen) = (null, null, null);
        (_remindersScreen, _reminders, _audioScreen, _storeScreen) = (null, null, null, null);
        // Nothing downloads without the process.
        _taskbar.Show(null);
        (_connectionScreen, _downloadsScreen) = (null, null);
        Connections.Connect(null);
        ConnectionNotice.IsOpen = false;
        _audio.Stop();
        // Their files came from it.
        (BooksPage.Covers.Bridge, EpisodesPage.Covers.Bridge) = (null, null);
        // Nothing plays without the process.
        MiniPlayer.Model.Connect(_ => Task.CompletedTask);
        EpisodeBar.Model.Connect(_ => Task.CompletedTask);
        _routes.Connect(null);
        // Nobody is left to say when to install what was downloaded. The next check finds it again.
        if (ProfilePage.Model.UpdateStep == StoreUpdateStep.Waiting) ProfilePage.Model.UpdateStep = StoreUpdateStep.None;
        CloseNotice();
    }

    // Until the shared code tells the app's language, which follows the device's too until the person picks one.
    private static string DeviceLocale() => CultureInfo.CurrentUICulture switch
    {
        { Name: "pt-BR" } => "pt-BR",
        { TwoLetterISOLanguageName: "es" } => "es",
        _ => "en",
    };

    private static RectInt32? ReadTestArea()
    {
        var parts = Environment.GetEnvironmentVariable("BIBLE_PLANNER_TEST_AREA")?.Split(',');
        return parts is { Length: 4 }
            ? new RectInt32(int.Parse(parts[0], CultureInfo.InvariantCulture), int.Parse(parts[1], CultureInfo.InvariantCulture),
                int.Parse(parts[2], CultureInfo.InvariantCulture), int.Parse(parts[3], CultureInfo.InvariantCulture))
            : null;
    }
}
