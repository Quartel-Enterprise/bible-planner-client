using BiblePlanner.App.Dialogs;
using BiblePlanner.Client.Localization;
using BiblePlanner.Client.Reminders;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;

namespace BiblePlanner.App.Reminders;

/// <summary>Whether the app reminds of the day's reading, and at what time.</summary>
public sealed partial class ReadingReminderDialog : RouteDialog
{
    // Longer than a slow disk takes to save it, or the switch would go back and forth.
    private static readonly TimeSpan AnswerTime = TimeSpan.FromSeconds(4);

    private readonly Func<object, Task> _send;
    private readonly ToggleSwitch _switch;
    private readonly TimePicker _time;
    private readonly StackPanel _blocked;
    private ReadingReminderState? _state;
    // What was asked for and the shared state doesn't say yet.
    private bool? _wantedOn;
    // The shared code drops a change asked for while it still plans the one before, and no state says so.
    private readonly DispatcherTimer _unanswered = new() { Interval = AnswerTime };

    public ReadingReminderDialog(AppStrings strings, Func<object, Task> send)
    {
        _send = send;
        Title = strings.Get("reading_reminder_title");
        CloseButtonText = strings.Get("sheet_close");
        _switch = new ToggleSwitch { Header = strings.Get("reading_reminder_every_day"), OnContent = "", OffContent = "" };
        _time = new TimePicker { Header = strings.Get("reading_reminder_time") };
        var settings = new Button { Content = strings.Get("reading_reminder_open_settings") };
        settings.Click += async (_, _) => await send(ReminderEvents.OpenSettings);
        _blocked = new StackPanel
        {
            Spacing = 8,
            Children = { new TextBlock { Text = strings.Get("windows_reading_reminder_blocked"), TextWrapping = TextWrapping.Wrap }, settings },
        };
        Content = new ScrollViewer
        {
            Content = new StackPanel
            {
                Spacing = 20,
                Children =
                {
                    new TextBlock { Text = strings.Get("windows_reading_reminder_description"), TextWrapping = TextWrapping.Wrap },
                    _blocked,
                    _switch,
                    _time,
                },
            },
        };
        // Both are also raised when the shared state sets them.
        _switch.Toggled += async (_, _) =>
        {
            if ((_wantedOn ?? _state?.IsOn) is not { } shown || _switch.IsOn == shown) return;
            _wantedOn = _switch.IsOn;
            _unanswered.Stop();
            _unanswered.Start();
            await send(ReminderEvents.SetOn(_switch.IsOn));
        };
        _unanswered.Tick += (_, _) =>
        {
            _unanswered.Stop();
            if (_wantedOn is null || _state is null) return;
            // Back to what it really is, to be asked for again.
            _wantedOn = null;
            _switch.IsOn = _state.IsOn;
        };
        Closed += (_, _) => _unanswered.Stop();
        _time.SelectedTimeChanged += async (_, change) =>
        {
            if (change.NewTime is not { } time || _state is null || TimeOnly.FromTimeSpan(time) == _state.Time) return;
            await send(ReminderEvents.SetTime(TimeOnly.FromTimeSpan(time)));
        };
    }

    public void Update(ReadingReminderState state)
    {
        _state = state;
        _wantedOn = null;
        _switch.IsOn = state.IsOn;
        _switch.IsEnabled = !state.IsBlocked;
        _time.IsEnabled = state.IsOn;
        _time.SelectedTime = state.Time.ToTimeSpan();
        _blocked.Visibility = Visible.When(state.IsBlocked);
    }

    /// <summary>The window is in front again.</summary>
    public Task ResumeAsync() => _send(ReminderEvents.Resume);

    protected override Task ConfirmAsync() => CancelAsync();

    protected override Task CancelAsync() => _send(ReminderEvents.Dismiss);
}
