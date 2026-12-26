using BiblePlanner.App.Dialogs;
using BiblePlanner.Client.Localization;
using BiblePlanner.Client.Preferences;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Controls;

namespace BiblePlanner.App.Preferences;

/// <summary>Whether the app suggests the study of a day that was just read, and how.</summary>
public sealed partial class StudySuggestionDialog : RouteDialog
{
    private static readonly StudySuggestionMode[] Modes = [StudySuggestionMode.DIALOG, StudySuggestionMode.BANNER];

    private readonly Func<object, Task> _send;
    private readonly ToggleSwitch _switch;
    private readonly RadioButtons _modes;
    private readonly SyncSwitch _sync;
    private StudySuggestionState? _state;
    // What was asked for and the shared state doesn't say yet.
    private bool? _wantedEnabled;
    private StudySuggestionMode? _wantedMode;

    public StudySuggestionDialog(AppStrings strings, Func<object, Task> send)
    {
        _send = send;
        Title = strings.Get("study_suggestion_title");
        CloseButtonText = strings.Get("sheet_close");
        _switch = new ToggleSwitch { Header = strings.Get("study_suggestion_toggle_title"), OnContent = "", OffContent = "" };
        _modes = new RadioButtons
        {
            Header = strings.Get("study_suggestion_how_it_appears"),
            ItemsSource = Modes.Select(mode => Option(strings, mode.ToString().ToLowerInvariant())).ToArray(),
        };
        _sync = new SyncSwitch(strings, strings.Get("study_suggestion_sync_description"), send);
        Content = new ScrollViewer
        {
            Content = new StackPanel
            {
                Spacing = 20,
                Children =
                {
                    new TextBlock { Text = strings.Get("study_suggestion_description"), TextWrapping = TextWrapping.Wrap },
                    _switch,
                    _modes,
                    _sync,
                },
            },
        };
        // Also raised when the shared state sets them, and a second change may come before the state of the first one.
        _switch.Toggled += async (_, _) =>
        {
            if ((_wantedEnabled ?? _state?.IsEnabled) is not { } shown || _switch.IsOn == shown) return;
            _wantedEnabled = _switch.IsOn;
            await send(StudySuggestionEvents.SetEnabled(_switch.IsOn));
        };
        _modes.SelectionChanged += async (_, _) =>
        {
            if (_modes.SelectedIndex < 0) return;
            var mode = Modes[_modes.SelectedIndex];
            if (mode == (_wantedMode ?? _state?.Mode)) return;
            _wantedMode = mode;
            await send(StudySuggestionEvents.Select(mode));
        };
    }

    public void Update(StudySuggestionState state)
    {
        _state = state;
        (_wantedEnabled, _wantedMode) = (null, null);
        _switch.IsOn = state.IsEnabled == true;
        _modes.IsEnabled = state.IsEnabled == true;
        _modes.SelectedIndex = state.Mode is { } mode ? Array.IndexOf(Modes, mode) : -1;
        _sync.Update(state.IsSyncOn);
    }

    protected override Task ConfirmAsync() => CancelAsync();

    protected override Task CancelAsync() => _send(PreferenceEvents.Dismiss);

    private static RadioButton Option(AppStrings strings, string mode)
    {
        var (title, description) = (
            strings.Get($"study_suggestion_mode_{mode}_title"),
            strings.Get($"study_suggestion_mode_{mode}_description"));
        var option = new RadioButton
        {
            Content = new StackPanel
            {
                Children =
                {
                    new TextBlock { Text = title },
                    new TextBlock
                    {
                        Text = description,
                        Style = (Style)Application.Current.Resources["CaptionTextBlockStyle"],
                        Opacity = 0.7,
                        TextWrapping = TextWrapping.Wrap,
                    },
                },
            },
        };
        AutomationProperties.SetName(option, title);
        AutomationProperties.SetHelpText(option, description);
        return option;
    }
}
