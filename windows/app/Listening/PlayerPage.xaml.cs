using BiblePlanner.Client.App;
using BiblePlanner.Client.Listening;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Controls.Primitives;
using Microsoft.UI.Xaml.Input;
using Windows.System;

namespace BiblePlanner.App.Listening;

/// <summary>All of the player: where the voice is, and how it reads.</summary>
public sealed partial class PlayerPage : UserControl, IRoutePage
{
    private static readonly TimeSpan SeekDelay = TimeSpan.FromMilliseconds(200);

    // Dragging tells every point it goes through, and only where it stops is worth playing from.
    private readonly DispatcherTimer _seek = new() { Interval = SeekDelay };
    private bool _isDrawing;
    private bool _hasFocused;
    // While the slider is held, a pause in the drag is not where it stops.
    private bool _isHeld;
    private bool _isSeekPending;
    private AppTexts _texts;

    public PlayerPage(Func<object, Task> send, AppTexts texts)
    {
        _texts = texts;
        Model = new PlayerPageModel(send);
        InitializeComponent();
        ApplyTexts(texts);
        Model.PropertyChanged += (_, change) =>
        {
            switch (change.PropertyName)
            {
                case nameof(Model.Progress):
                    DrawProgress();
                    break;
                case nameof(Model.CanPlay) when Model.CanPlay && !_hasFocused:
                    // Not before, since a disabled button takes no focus; and once, so it is never taken from elsewhere.
                    _hasFocused = true;
                    DispatcherQueue.TryEnqueue(() => PlayButton.Focus(FocusState.Programmatic));
                    break;
                case nameof(Model.Speeds):
                case nameof(Model.SpeedIndex):
                    DrawChoices(SpeedBox, Model.Speeds, Model.SpeedIndex);
                    break;
                case nameof(Model.SleepOptions):
                case nameof(Model.SleepIndex):
                    DrawChoices(SleepBox, Model.SleepOptions, Model.SleepIndex);
                    break;
                case nameof(Model.Previous):
                case nameof(Model.Next):
                    NameChapters();
                    break;
            }
        };
        AutomationProperties.SetLabeledBy(ProgressSlider, VerseLabel);
        // The slider handles the pointer itself, so these listen to what it handled too.
        ProgressSlider.AddHandler(PointerPressedEvent, new PointerEventHandler((_, _) => _isHeld = true), true);
        ProgressSlider.AddHandler(PointerReleasedEvent, new PointerEventHandler(OnProgressReleased), true);
        ProgressSlider.AddHandler(PointerCaptureLostEvent, new PointerEventHandler(OnProgressReleased), true);
        _seek.Tick += OnSeek;
    }

    public PlayerPageModel Model { get; }

    public void ApplyTexts(AppTexts texts)
    {
        _texts = texts;
        var strings = texts.Strings;
        SpeedLabel.Text = strings.Get("listening_player_speed");
        SleepLabel.Text = strings.Get("listening_player_sleep_timer");
        AutoNextLabel.Text = strings.Get("listening_player_auto_next");
        HighlightLabel.Text = strings.Get("listening_player_word_highlight");
        VoiceNote.Text = strings.Get("listening_player_ai_voice");
        AutomationProperties.SetName(SpeedBox, SpeedLabel.Text);
        AutomationProperties.SetName(SleepBox, SleepLabel.Text);
        AutomationProperties.SetName(AutoNextSwitch, AutoNextLabel.Text);
        AutomationProperties.SetName(HighlightSwitch, HighlightLabel.Text);
        Label(PreviousVerseButton, strings.Get("listening_player_previous_verse"));
        Label(NextVerseButton, strings.Get("listening_player_next_verse"));
        Model.UpdateTexts(texts);
        NameChapters();
    }

    public void Leave() => _seek.Stop();

    public Task GoBackAsync() => Model.GoBackAsync();

    private static void Label(Button button, string name)
    {
        AutomationProperties.SetName(button, name);
        ToolTipService.SetToolTip(button, name);
    }

    private void NameChapters()
    {
        Label(PreviousChapterButton, NameOf("read_previous_chapter", Model.Previous));
        Label(NextChapterButton, NameOf("read_next_chapter", Model.Next));
    }

    private string NameOf(string button, string chapter) => chapter == ""
        ? _texts.Strings.Get(button)
        : _texts.Strings.Get($"{button}_named", chapter);

    // Both again whichever changed: new choices leave the box with none picked.
    private static void DrawChoices(ComboBox box, IReadOnlyList<string> choices, int index)
    {
        if (!ReferenceEquals(box.ItemsSource, choices)) box.ItemsSource = choices;
        box.SelectedIndex = index;
    }

    private void DrawProgress()
    {
        // Not from under the hand of whoever is moving it.
        if (_seek.IsEnabled || _isHeld || _isSeekPending) return;
        _isDrawing = true;
        ProgressSlider.Value = Model.Progress;
        _isDrawing = false;
    }

    private void OnProgressChanged(object sender, RangeBaseValueChangedEventArgs e)
    {
        if (_isDrawing) return;
        _isSeekPending = true;
        _seek.Stop();
        _seek.Start();
    }

    private void OnProgressReleased(object sender, PointerRoutedEventArgs e)
    {
        if (!_isHeld) return;
        _isHeld = false;
        if (!_isSeekPending) return;
        _seek.Stop();
        _seek.Start();
    }

    // The voice only starts from a verse, so a step of the slider's own could land on the same one again.
    private async void OnProgressKey(object sender, KeyRoutedEventArgs e)
    {
        if (e.Key is not (VirtualKey.Left or VirtualKey.Down or VirtualKey.Right or VirtualKey.Up)) return;
        e.Handled = true;
        if (e.Key is VirtualKey.Left or VirtualKey.Down) await Model.PreviousVerseAsync();
        else await Model.NextVerseAsync();
    }

    private async void OnSeek(object? sender, object e)
    {
        _seek.Stop();
        // Once it is let go, which starts the wait again.
        if (_isHeld) return;
        _isSeekPending = false;
        await Model.SeekAsync(ProgressSlider.Value);
    }

    private async void OnActionClick(object sender, RoutedEventArgs e) => await Model.ActAsync();

    private async void OnPlayClick(object sender, RoutedEventArgs e) => await Model.PlayPauseAsync();

    private async void OnPreviousVerseClick(object sender, RoutedEventArgs e) => await Model.PreviousVerseAsync();

    private async void OnNextVerseClick(object sender, RoutedEventArgs e) => await Model.NextVerseAsync();

    private async void OnPreviousChapterClick(object sender, RoutedEventArgs e) => await Model.PreviousChapterAsync();

    private async void OnNextChapterClick(object sender, RoutedEventArgs e) => await Model.NextChapterAsync();

    private async void OnSpeedChanged(object sender, SelectionChangedEventArgs e) =>
        await Model.SelectSpeedAsync(SpeedBox.SelectedIndex);

    private async void OnSleepChanged(object sender, SelectionChangedEventArgs e) =>
        await Model.SelectSleepTimerAsync(SleepBox.SelectedIndex);

    private async void OnAutoNextToggled(object sender, RoutedEventArgs e) => await Model.SetAutoNextAsync(AutoNextSwitch.IsOn);

    private async void OnHighlightToggled(object sender, RoutedEventArgs e) =>
        await Model.SetWordHighlightAsync(HighlightSwitch.IsOn);
}
