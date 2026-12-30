using BiblePlanner.App.Dialogs;
using BiblePlanner.Client.App;
using BiblePlanner.Client.Episodes;
using Microsoft.UI.Input;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Controls.Primitives;
using Microsoft.UI.Xaml.Input;
using Microsoft.UI.Xaml.Media;
using Windows.System;
using Windows.UI.Core;

namespace BiblePlanner.App.Episodes;

/// <summary>An episode's player: its picture and what plays it, beside the series and the transcript.</summary>
public sealed partial class EpisodePlayerPage : UserControl, IRoutePage
{
    // Under it, the series goes under the picture.
    private const double WidePage = 900;
    private const double SideWidth = 380;
    // Of the page without what is beside the picture, its padding included.
    private const double TimeBesideButtonsWidth = 500;
    private const double SideUnderHeight = 480;
    // Leaves the title in view under the picture.
    private const double TallestPicture = 0.68;
    private const double TallestInTheater = 0.8;

    private readonly Action<AppNotice> _showNotice;
    private readonly Action<bool> _setFullScreen;
    private readonly EpisodeStage _stage;
    private readonly SeekSlider _seek;
    private readonly Thickness _timeMargin;
    private readonly PageDialogs _own;
    private AppTexts _texts;
    private XamlRoot? _root;
    private bool _isInView = true;
    private bool _isArranging;

    public EpisodePlayerPage(
        Func<object, Task> send,
        DialogQueue dialogs,
        Action<AppNotice> showNotice,
        Action<bool> setFullScreen,
        AppTexts texts)
    {
        (_showNotice, _setFullScreen, _texts) = (showNotice, setFullScreen, texts);
        _own = new PageDialogs(dialogs);
        Model = new EpisodePlayerModel(send);
        InitializeComponent();
        StageHost.Child = _stage = new EpisodeStage(Model, texts);
        _seek = new SeekSlider(ProgressSlider, Model.SeekAsync);
        _timeMargin = TimeText.Margin;
        ApplyTexts(texts);
        SideBar.SelectedItem = EpisodesItem;
        // The picture takes what they leave of the whole screen, and they are lower with the time beside the buttons.
        Controls.SizeChanged += (_, _) =>
        {
            if (IsFullScreen) SizeStage();
        };
        Model.PropertyChanged += OnModelChanged;
        // Not before, since the screen the page tells is still opening.
        Loaded += OnLoaded;
        RegisterPropertyChangedCallback(VisibilityProperty, async (_, _) => await TellShownAsync());
    }

    public EpisodePlayerModel Model { get; }

    /// <summary>Whether the picture has the whole screen.</summary>
    public bool IsFullScreen { get; private set; }

    public void ApplyTexts(AppTexts texts)
    {
        _texts = texts;
        var strings = texts.Strings;
        AutomationProperties.SetName(ProgressSlider, strings.Get("episode_player_position"));
        Labels.Set(PreviousButton, strings.Get("episode_player_previous_episode"));
        Labels.Set(BackwardButton, strings.Get("episode_player_skip_backward"));
        Labels.Set(ForwardButton, strings.Get("episode_player_skip_forward"));
        Labels.Set(NextButton, strings.Get("episode_player_next_episode"));
        Labels.Set(SettingsButton, strings.Get("episode_player_settings"));
        Labels.Set(ShareButton, strings.Get("episode_player_share"));
        Labels.Set(LikeButton, strings.Get("episode_player_like"));
        Labels.Set(DislikeButton, strings.Get("episode_player_dislike"));
        CopyItem.Text = strings.Get("windows_copy_link");
        PartsExpander.Header = strings.Get("episode_player_parts");
        AutomationProperties.SetName(PartsList, strings.Get("episode_player_parts"));
        EpisodesItem.Text = strings.Get("episode_player_episodes");
        TranscriptItem.Text = strings.Get("episode_player_transcript");
        AutomationProperties.SetName(TranscriptList, strings.Get("episode_player_transcript"));
        LabelFullScreen();
        LabelTheater();
        _stage.ApplyTexts(texts);
        Model.UpdateTexts(texts);
    }

    public void Handle(EpisodePlayerAction action)
    {
        if (action.Frame is { } frame) Model.Move(frame);
        if (action.Notice is { } notice) _showNotice(notice.ToNotice(_texts.Strings));
    }

    public void Leave()
    {
        _seek.Stop();
        _own.Close();
        if (_root is not null) _root.Changed -= OnRootChanged;
        SetFullScreen(false);
    }

    public Task GoBackAsync() => Model.GoBackAsync();

    public bool LeaveInner()
    {
        if (!IsFullScreen) return false;
        SetFullScreen(false);
        return true;
    }

    private void LabelFullScreen()
    {
        Labels.Set(FullScreenButton, _texts.Strings.Get(IsFullScreen ? "episode_player_exit_full_screen" : "episode_player_full_screen"));
        FullScreenIcon.Glyph = IsFullScreen ? "\uE73F" : "\uE740";
    }

    private async void OnLoaded(object sender, RoutedEventArgs e)
    {
        Loaded -= OnLoaded;
        _root = XamlRoot;
        _root.Changed += OnRootChanged;
        PlayButton.Focus(FocusState.Programmatic);
        await TellShownAsync();
        // Opened in a window already minimized, which no change tells.
        await TellVisibleAsync(_root);
    }

    // With another page over it, the bar under the pages takes its place.
    private async Task TellShownAsync()
    {
        if (_root is null) return;
        // The page over it has no way out of the full screen.
        if (Visibility == Visibility.Collapsed) SetFullScreen(false);
        await Model.SetShownAsync(Visibility == Visibility.Visible);
        ShowOwnDialogs();
    }

    // A minimized window has no one looking, while the sound goes on.
    private async void OnRootChanged(XamlRoot sender, XamlRootChangedEventArgs args) => await TellVisibleAsync(sender);

    private async Task TellVisibleAsync(XamlRoot root)
    {
        if (root.IsHostVisible == _isInView) return;
        _isInView = root.IsHostVisible;
        await Model.SetVisibleAsync(_isInView);
    }

    private void OnModelChanged(object? sender, System.ComponentModel.PropertyChangedEventArgs change)
    {
        switch (change.PropertyName)
        {
            case nameof(Model.Position):
            case nameof(Model.Duration):
                _seek.Draw(Model.Position, Model.Duration);
                break;
            case nameof(Model.IsLoaded):
                Arrange();
                break;
            case nameof(Model.IsTheaterOn):
                LabelTheater();
                // Arrange itself tells the model the room it has, and goes on with what that changed.
                if (!_isArranging) Arrange();
                break;
            case nameof(Model.IsTranscriptOpen):
                SideBar.SelectedItem = Model.IsTranscriptOpen ? TranscriptItem : EpisodesItem;
                FollowLine();
                break;
            case nameof(Model.CurrentLine):
                FollowLine();
                break;
            case nameof(Model.IsLiked):
            case nameof(Model.IsDisliked):
                ShowVote();
                break;
            case nameof(Model.CelebratedCount):
            case nameof(Model.IsShortcutListOpen):
                ShowOwnDialogs();
                break;
        }
    }

    private void FollowLine()
    {
        if (Model is { IsTranscriptOpen: true, CurrentLine: { } line })
        {
            TranscriptList.ScrollIntoView(line, ScrollIntoViewAlignment.Default);
        }
    }

    // A click flips the button itself, and the vote is the shared code's to decide.
    private void ShowVote() => (LikeButton.IsChecked, DislikeButton.IsChecked) = (Model.IsLiked, Model.IsDisliked);

    // Of a page covered by another, they wait for it to be back in view.
    private void ShowOwnDialogs()
    {
        var isShown = Visibility == Visibility.Visible;
        _own.Follow(PageDialog.Celebration, isShown && Model.CelebratedCount is { } count
            ? () => SeriesDialogs.CreateCelebration(
                Model.BookName,
                count,
                _texts.Strings,
                () => _own.CloseThenAsync(PageDialog.Celebration, () => Model.FinishCelebrationAsync(count)))
            : null);
        _own.Follow(PageDialog.Shortcuts, isShown && Model.IsShortcutListOpen
            ? () => new ShortcutsDialog(
                Model.ShortcutRows,
                _texts.Strings,
                () => _own.CloseThenAsync(PageDialog.Shortcuts, Model.DismissShortcutListAsync))
            : null);
    }

    private void LabelTheater()
    {
        Labels.Set(TheaterButton, _texts.Strings.Get(Model.IsTheaterOn ? "episode_player_default_view" : "episode_player_theater_mode"));
        TheaterIcon.Glyph = Model.IsTheaterOn ? "\uE73F" : "\uE799";
    }

    private void OnSizeChanged(object sender, SizeChangedEventArgs e) => Arrange();

    private void Arrange()
    {
        var hasRoom = Layout.ActualWidth >= WidePage;
        // A narrow page already is what the button asks for, and so is the full screen.
        _isArranging = true;
        Model.SetTheaterRoom(hasRoom && !IsFullScreen);
        _isArranging = false;
        var isWide = hasRoom && !Model.IsTheaterOn;
        SideColumn.Width = new GridLength(isWide && !IsFullScreen ? SideWidth : 0);
        PlaceTime(Layout.ActualWidth - SideColumn.Width.Value >= TimeBesideButtonsWidth);
        // Not only narrowed, or the keyboard would still reach what is out of view.
        SideBeside.Visibility = SideUnder.Visibility = Details.Visibility = Visible.When(Model.IsLoaded && !IsFullScreen);
        MoveSide(isWide ? SideBeside : SideUnder);
        Side.Height = isWide ? double.NaN : SideUnderHeight;
        Player.Padding = new Thickness(IsFullScreen ? 0 : 24);
        Controls.Padding = IsFullScreen ? new Thickness(24, 0, 24, 12) : default;
        StageHost.CornerRadius = new CornerRadius(IsFullScreen ? 0 : 8);
        Scroller.VerticalScrollMode = IsFullScreen ? ScrollMode.Disabled : ScrollMode.Auto;
        Scroller.VerticalScrollBarVisibility = IsFullScreen ? ScrollBarVisibility.Disabled : ScrollBarVisibility.Auto;
        SizeStage();
    }

    private void SizeStage()
    {
        var width = Layout.ActualWidth - SideColumn.Width.Value - 2 * Player.Padding.Left;
        if (IsFullScreen)
        {
            StageHost.Width = Math.Max(0, width);
            StageHost.Height = Math.Max(0, Layout.ActualHeight - Controls.ActualHeight - Player.Spacing);
            return;
        }
        var height = Math.Min(width * 9 / 16, Layout.ActualHeight * (Model.IsTheaterOn ? TallestInTheater : TallestPicture));
        StageHost.Height = Math.Max(0, height);
        StageHost.Width = StageHost.Height * 16 / 9;
    }

    private void PlaceTime(bool isBesideButtons)
    {
        if (isBesideButtons == (TimeUnderSlider.Child is null)) return;
        if (isBesideButtons)
        {
            TimeUnderSlider.Child = null;
            PlayButtons.Children.Add(TimeText);
        }
        else
        {
            PlayButtons.Children.Remove(TimeText);
            TimeUnderSlider.Child = TimeText;
        }
        TimeText.Margin = isBesideButtons ? _timeMargin : new Thickness(0, 0, 0, 8);
    }

    private void MoveSide(Border place)
    {
        if (place.Child is not null) return;
        // It loses the focus on its way, and the keys of the player only arrive while the page has it.
        var hadFocus = FocusWithin.Find(Side) is not null;
        (SideBeside.Child, SideUnder.Child) = (null, null);
        place.Child = Side;
        if (hadFocus) PlayButton.Focus(FocusState.Programmatic);
    }

    private void SetFullScreen(bool isOn)
    {
        if (isOn == IsFullScreen) return;
        IsFullScreen = isOn;
        _setFullScreen(isOn);
        LabelFullScreen();
        Arrange();
        Scroller.ChangeView(null, 0, null, disableAnimation: true);
    }

    private async void OnKey(object sender, KeyRoutedEventArgs e)
    {
        // The slider and the lists have their own use for them.
        if (FocusManager.GetFocusedElement(XamlRoot) is Slider or ListViewItem or SelectorBarItem) return;
        var key = e.Key switch
        {
            VirtualKey.Left => "left",
            VirtualKey.Right => "right",
            VirtualKey.Home => "home",
            VirtualKey.End => "end",
            _ => null,
        };
        // Alt and Left go back.
        if (key is null || e.KeyStatus.IsMenuKeyDown || Model.FindShortcut(key) is null) return;
        e.Handled = true;
        await PressAsync(key, e.KeyStatus.WasKeyDown);
    }

    // The keys go by what they type, so they are the same ones on any keyboard.
    private async void OnCharacter(UIElement sender, CharacterReceivedRoutedEventArgs args)
    {
        if (char.IsControl(args.Character)) return;
        // Alt opens menus, but with Control it is the AltGr some keyboards type a symbol like "?" with.
        if (args.KeyStatus.IsMenuKeyDown && (char.IsLetter(args.Character) || !IsHeld(VirtualKey.Control))) return;
        // The space bar presses the button in focus.
        if (args.Character == ' ' && FocusManager.GetFocusedElement(XamlRoot) is ButtonBase or ListViewItem or SelectorBarItem) return;
        await PressAsync(PlayerShortcuts.NameOf(args.Character, IsHeld(VirtualKey.Shift)), args.KeyStatus.WasKeyDown);
    }

    private static bool IsHeld(VirtualKey key) =>
        InputKeyboardSource.GetKeyStateForCurrentThread(key).HasFlag(CoreVirtualKeyStates.Down);

    private async Task PressAsync(string key, bool isRepeat)
    {
        switch (await Model.PressAsync(key, isRepeat))
        {
            case PlayerShortcut.FULL_SCREEN:
                SetFullScreen(!IsFullScreen);
                break;
            case PlayerShortcut.MINIMIZE:
                await Model.GoBackAsync();
                break;
        }
    }

    // Made as it opens, with what is picked then.
    private void OnSettingsOpening(object? sender, object e)
    {
        SettingsMenu.Items.Clear();
        if (Model.Settings is not { } settings) return;
        var strings = _texts.Strings;
        SettingsMenu.Items.Add(CreateChoices(
            $"{strings.Get("episode_player_speed")}: {EpisodePlayerModel.SpeedOf(settings.Speed, strings)}",
            settings.Speeds,
            settings.Speed,
            speed => EpisodePlayerModel.SpeedOf(speed, strings),
            EpisodePlayerEvents.SetSpeed));
        SettingsMenu.Items.Add(CreateChoices(
            $"{strings.Get("episode_player_sleep_timer")}: {Model.SleepTimer}",
            settings.SleepTimerOptions,
            settings.SleepTimer,
            option => EpisodePlayerModel.SleepTimerOf(option, strings),
            EpisodePlayerEvents.SetSleepTimer));
        if (settings.Languages.Count > 1)
        {
            SettingsMenu.Items.Add(CreateChoices(
                strings.Get("episode_player_audio_language"),
                settings.Languages,
                settings.Language,
                _texts.LanguageName,
                EpisodePlayerEvents.SelectLanguage));
        }
        SettingsMenu.Items.Add(new MenuFlyoutSeparator());
        AddSwitch("episode_player_show_subtitles", settings.AreSubtitlesOn, EpisodePlayerEvents.SetSubtitles);
        AddSwitch("episode_player_show_speaker", settings.AreSpeakerNamesOn, EpisodePlayerEvents.SetSpeakerNames);
        AddSwitch("episode_player_audio_only", Model.IsAudioOnly, EpisodePlayerEvents.SetAudioOnly);
        AddSwitch("episode_player_autoplay", settings.IsAutoPlayOn, EpisodePlayerEvents.SetAutoPlay);
        SettingsMenu.Items.Add(new MenuFlyoutSeparator());
        var shortcuts = new MenuFlyoutItem { Text = strings.Get("episode_player_shortcuts") };
        shortcuts.Click += async (_, _) => await Model.SendAsync(EpisodePlayerEvents.OpenShortcutList);
        SettingsMenu.Items.Add(shortcuts);

        void AddSwitch(string name, bool isOn, Func<bool, object> toEvent)
        {
            var item = new ToggleMenuFlyoutItem { Text = strings.Get(name), IsChecked = isOn };
            item.Click += async (_, _) => await Model.SendAsync(toEvent(!isOn));
            SettingsMenu.Items.Add(item);
        }
    }

    private MenuFlyoutSubItem CreateChoices<T>(
        string title,
        IReadOnlyList<T> choices,
        T picked,
        Func<T, string> textOf,
        Func<T, object> toEvent)
    {
        var menu = new MenuFlyoutSubItem { Text = title };
        foreach (var choice in choices)
        {
            var item = new RadioMenuFlyoutItem
            {
                Text = textOf(choice),
                GroupName = title,
                IsChecked = EqualityComparer<T>.Default.Equals(choice, picked),
            };
            item.Click += async (_, _) => await Model.SendAsync(toEvent(choice));
            menu.Items.Add(item);
        }
        return menu;
    }

    private void OnShareOpening(object? sender, object e)
    {
        CopyAtItem.Visibility = Visible.With(Model.LinkOf(isAtPosition: true));
        CopyAtItem.Text = _texts.Strings.Get("windows_copy_link_at", Model.PositionText);
    }

    private async void OnCopyClick(object sender, RoutedEventArgs e) => await CopyAsync(isAtPosition: false);

    private async void OnCopyAtClick(object sender, RoutedEventArgs e) => await CopyAsync(isAtPosition: true);

    private async Task CopyAsync(bool isAtPosition)
    {
        if (Model.LinkOf(isAtPosition) is not { } link || !Copying.TryCopy(link)) return;
        _showNotice(AppNotice.Success(_texts.Strings.Get("verse_selection_copied_to_clipboard")));
        await Model.ReportLinkAsync(isAtPosition);
    }

    private async void OnDownloadClick(object sender, RoutedEventArgs e)
    {
        var number = Model.EpisodeNumber;
        if (!await Model.ToggleDownloadAsync()) return;
        _own.Show(PageDialog.Removal, () => SeriesDialogs.CreateRemoval(
            number,
            _texts.Strings,
            () => _own.CloseThenAsync(PageDialog.Removal, () => Model.DeleteDownloadAsync(number)),
            () => _own.CloseThenAsync(PageDialog.Removal)));
    }

    private async void OnSideChanged(SelectorBar sender, SelectorBarSelectionChangedEventArgs args) =>
        await Model.ShowTranscriptAsync(ReferenceEquals(sender.SelectedItem, TranscriptItem));

    private async void OnLikeClick(object sender, RoutedEventArgs e) => await VoteAsync(EpisodeVote.LIKE);

    private async void OnDislikeClick(object sender, RoutedEventArgs e) => await VoteAsync(EpisodeVote.DISLIKE);

    private async Task VoteAsync(EpisodeVote vote)
    {
        ShowVote();
        await Model.VoteAsync(vote);
    }

    private async void OnFinishedClick(object sender, RoutedEventArgs e) => await Model.ToggleFinishedAsync();

    private async void OnEpisodeOpened(EpisodeModel episode) => await Model.OpenEpisodeAsync(episode);

    private async void OnLineClick(object sender, ItemClickEventArgs e) => await Model.OpenLineAsync((PlayerLineModel)e.ClickedItem);

    private async void OnPartClick(object sender, ItemClickEventArgs e) => await Model.OpenPartAsync((PlayerLineModel)e.ClickedItem);

    private async void OnPlayClick(object sender, RoutedEventArgs e) => await Model.PlayPauseAsync();

    private async void OnBackwardClick(object sender, RoutedEventArgs e) => await Model.SkipBackwardAsync();

    private async void OnForwardClick(object sender, RoutedEventArgs e) => await Model.SkipForwardAsync();

    private async void OnPreviousClick(object sender, RoutedEventArgs e) => await Model.PreviousEpisodeAsync();

    private async void OnNextClick(object sender, RoutedEventArgs e) => await Model.NextEpisodeAsync();

    private async void OnTheaterClick(object sender, RoutedEventArgs e) => await Model.ToggleTheaterAsync();

    private void OnFullScreenClick(object sender, RoutedEventArgs e) => SetFullScreen(!IsFullScreen);
}
