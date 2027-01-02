using BiblePlanner.App.Dialogs;
using BiblePlanner.Client.App;
using BiblePlanner.Client.Completion;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Automation.Peers;
using Microsoft.UI.Xaml.Controls;

namespace BiblePlanner.App.Completion;

/// <summary>Says a day of the plan was read, and suggests its study.</summary>
public sealed partial class CompletionDialog : RouteDialog
{
    private readonly CompletionModel _model;
    private readonly TextBlock _kicker = Text("KickerStyle");
    private readonly TextBlock _body = Text("BodyTextBlockStyle");
    private readonly TextBlock _studyTitle = Text("BodyStrongTextBlockStyle");
    private readonly TextBlock _studySubtitle = Text("SecondaryTextStyle");
    private readonly TextBlock _hint = Text("SecondaryTextStyle");
    private readonly TextBlock _reminderTitle = Text("BodyStrongTextBlockStyle");
    private readonly TextBlock _reminderText = Text("SecondaryTextStyle");
    private readonly StackPanel _reminderButtons;
    private readonly Border _reminder;
    // The dialog's own, from its template.
    private Button? _primary;
    private Button? _close;

    public CompletionDialog(AppTexts texts, Func<object, Task> send)
    {
        _model = new CompletionModel(send);
        _model.UpdateTexts(texts);
        CloseButtonText = texts.Strings.Get("sheet_close");
        // Until a study is offered, which may never be: Update only sets it again when the button's text changes.
        DefaultButton = ContentDialogButton.Close;
        // A third button in the row would have no room for its text.
        var neverShow = new HyperlinkButton
        {
            Content = texts.Strings.Get("day_reading_complete_never_show"),
            Padding = new Thickness(0, 4, 0, 4),
        };
        neverShow.Click += async (_, _) => await AnswerAsync(_model.NeverShowAgainAsync);
        var accept = new Button { Content = texts.Strings.Get("day_reading_complete_reminder_accept") };
        accept.Click += async (_, _) => await _model.AcceptReminderAsync();
        var decline = new Button { Content = texts.Strings.Get("day_reading_complete_reminder_decline") };
        decline.Click += async (_, _) => await _model.DeclineReminderAsync();
        _reminderButtons = new StackPanel
        {
            Orientation = Orientation.Horizontal,
            Spacing = 8,
            Margin = new Thickness(0, 10, 0, 0),
            Children = { accept, decline },
        };
        _reminder = new Border
        {
            Style = (Style)Application.Current.Resources["CardStyle"],
            Child = new StackPanel { Spacing = 2, Children = { _reminderTitle, _reminderText, _reminderButtons } },
        };
        AutomationProperties.SetLiveSetting(_reminderTitle, AutomationLiveSetting.Polite);
        var content = new StackPanel
        {
            Spacing = 12,
            Children =
            {
                _kicker,
                _body,
                new Border
                {
                    Style = (Style)Application.Current.Resources["CardStyle"],
                    Child = new StackPanel { Spacing = 2, Children = { _studyTitle, _studySubtitle } },
                },
                _hint,
                _reminder,
                neverShow,
            },
        };
        // With the offer it may not fit a low window.
        Content = new ScrollViewer { Content = content };
        // This is the way to never see it again.
        PassFirstFocusOver(accept, decline, neverShow);
    }

    public void Update(CompletionState state)
    {
        _model.Update(state);
        Title = _model.Title;
        _kicker.Text = _model.Kicker;
        _body.Text = _model.Body;
        _studyTitle.Text = _model.StudyTitle;
        _studySubtitle.Text = _model.StudySubtitle;
        _hint.Text = _model.Hint;
        _hint.Visibility = Visible.WithText(_model.Hint);
        UpdateReminder();
        // It has none until what it offers is known.
        if (PrimaryButtonText == _model.Button) return;
        // The one that goes away leaves it to Close.
        if (_model.Button == "" && _primary?.FocusState is not (null or FocusState.Unfocused)) _close?.Focus(FocusState.Programmatic);
        PrimaryButtonText = _model.Button;
        // Set again, since the dialog doesn't highlight one that shows up later.
        DefaultButton = ContentDialogButton.None;
        DefaultButton = _model.Button == "" ? ContentDialogButton.Close : ContentDialogButton.Primary;
        // Its button takes the focus from Close, and not from what the person went to.
        if (_model.Button != "" && HasCloseFocus())
        {
            // Asked again once the button shows: the person may have gone elsewhere since.
            DispatcherQueue.TryEnqueue(() =>
            {
                if (HasCloseFocus()) _primary?.Focus(FocusState.Programmatic);
            });
        }
    }

    private void UpdateReminder()
    {
        // The buttons go away with the answer, so Close takes the focus one of them had.
        if (!_model.IsReminderOffered && _reminderButtons.Children.Any(button => button.FocusState != FocusState.Unfocused))
        {
            _close?.Focus(FocusState.Programmatic);
        }
        _reminderButtons.Visibility = Visible.When(_model.IsReminderOffered);
        _reminder.Visibility = Visible.WithText(_model.ReminderTitle);
        _reminderText.Text = _model.ReminderText;
        if (_reminderTitle.Text == _model.ReminderTitle) return;
        _reminderTitle.Text = _model.ReminderTitle;
        // A live region is only read when told it changed.
        FrameworkElementAutomationPeer.FromElement(_reminderTitle)?.RaiseAutomationEvent(AutomationEvents.LiveRegionChanged);
    }

    private bool HasCloseFocus() => _close?.FocusState is not (null or FocusState.Unfocused);

    /// <summary>Without a connection the study didn't open, so the dialog stays to be answered again.</summary>
    public void Retry() => AskAgain();

    protected override void OnApplyTemplate()
    {
        base.OnApplyTemplate();
        _primary = GetTemplateChild("PrimaryButton") as Button;
        _close = GetTemplateChild("CloseButton") as Button;
    }

    protected override Task ConfirmAsync() => _model.OpenStudyAsync();

    protected override Task CancelAsync() => _model.CloseAsync();

    private static TextBlock Text(string style) => new()
    {
        Style = (Style)Application.Current.Resources[style],
        TextWrapping = TextWrapping.Wrap,
    };
}
