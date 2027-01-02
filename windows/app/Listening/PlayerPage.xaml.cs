using BiblePlanner.Client.App;
using BiblePlanner.Client.Listening;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Input;
using Windows.System;

namespace BiblePlanner.App.Listening;

/// <summary>All of the player: where the voice is, and how it reads.</summary>
public sealed partial class PlayerPage : UserControl, IRoutePage
{
    private readonly SeekSlider _seek;
    private bool _hasFocused;
    private AppTexts _texts;

    public PlayerPage(Func<object, Task> send, AppTexts texts)
    {
        _texts = texts;
        Model = new PlayerPageModel(send);
        InitializeComponent();
        _seek = new SeekSlider(ProgressSlider, Model.SeekAsync);
        Skipped.Attach(ProgressSlider);
        ApplyTexts(texts);
        Model.PropertyChanged += (_, change) =>
        {
            switch (change.PropertyName)
            {
                case nameof(Model.Progress):
                    _seek.Draw(Model.Progress);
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
        Labels.Set(PreviousVerseButton, strings.Get("listening_player_previous_verse"));
        Labels.Set(NextVerseButton, strings.Get("listening_player_next_verse"));
        Model.UpdateTexts(texts);
        NameChapters();
    }

    public void Leave()
    {
        _seek.Stop();
        Skipped.Stop();
    }

    public Task GoBackAsync() => Model.GoBackAsync();

    private void NameChapters()
    {
        Labels.Set(PreviousChapterButton, NameOf("read_previous_chapter", Model.Previous));
        Labels.Set(NextChapterButton, NameOf("read_next_chapter", Model.Next));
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

    private async void OnKey(object sender, KeyRoutedEventArgs e)
    {
        if (PlayerKeys.FindNamed(XamlRoot, e) is not { } key || Model.FindSkip(key) is not { } seconds) return;
        // With nowhere to skip to as well, or the slider in focus would step instead.
        e.Handled = true;
        await SkipAsync(seconds, e.KeyStatus.WasKeyDown);
    }

    private async void OnCharacter(UIElement sender, CharacterReceivedRoutedEventArgs args)
    {
        if (PlayerKeys.FindTyped(XamlRoot, args) is { } key && Model.FindSkip(key) is { } seconds)
        {
            await SkipAsync(seconds, args.KeyStatus.WasKeyDown);
        }
    }

    private async Task SkipAsync(int seconds, bool isRepeat)
    {
        if (!Model.CanSkip) return;
        Skipped.Add(seconds);
        await Model.SkipByAsync(seconds, isRepeat);
    }

    // The voice only starts from a verse, so a step of the slider's own could land on the same one again.
    private async void OnProgressKey(object sender, KeyRoutedEventArgs e)
    {
        if (e.Key is not (VirtualKey.Down or VirtualKey.Up or VirtualKey.Left or VirtualKey.Right)) return;
        e.Handled = true;
        // The page skips with them, and with Shift or Ctrl they do nothing here either.
        if (e.Key is VirtualKey.Left or VirtualKey.Right) return;
        if (e.Key is VirtualKey.Down) await Model.PreviousVerseAsync();
        else await Model.NextVerseAsync();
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
