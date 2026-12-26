using BiblePlanner.Client.Dialogs;
using BiblePlanner.Client.Localization;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Controls;

namespace BiblePlanner.App.Dialogs;

/// <summary>What deleting the progress removes and keeps, then how it goes until the shared code closes it.</summary>
public sealed partial class DeleteProgressDialog : RouteDialog
{
    private const string RemovedGlyph = "\uE711";
    private const string KeptGlyph = "\uE73E";

    private readonly AppStrings _strings;
    private readonly Func<object, Task> _send;
    private readonly StackPanel _question = new() { Spacing = 12 };
    private readonly InfoBar _error;
    private bool? _isSignedIn;

    public DeleteProgressDialog(AppStrings strings, Func<object, Task> send)
    {
        (_strings, _send) = (strings, send);
        _error = new InfoBar
        {
            IsClosable = false,
            Severity = InfoBarSeverity.Error,
            Message = strings.Get("delete_all_progress_error"),
        };
        Title = strings.Get("delete_all_progress_title");
        PrimaryButtonText = strings.Get("delete_all_progress_confirm");
        CloseButtonText = strings.Get("delete_all_progress_cancel");
        DefaultButton = ContentDialogButton.Close;
        IsPrimaryButtonEnabled = false;
    }

    public void Update(DeleteProgressState state)
    {
        var isAsking = state.Status == DeleteProgressStatus.Asking;
        IsPrimaryButtonEnabled = isAsking;
        CloseButtonText = isAsking ? _strings.Get("delete_all_progress_cancel") : "";
        PrimaryButtonText = isAsking ? _strings.Get("delete_all_progress_confirm") : "";
        if (isAsking) ShowQuestion(state.IsSignedIn == true);
        else ShowProgress(state.Status == DeleteProgressStatus.Deleted);
    }

    public void ShowError()
    {
        _error.IsOpen = true;
        AskAgain();
    }

    protected override Task ConfirmAsync()
    {
        _error.IsOpen = false;
        return _send(DialogEvents.Confirm);
    }

    protected override Task CancelAsync() => _send(DialogEvents.Cancel);

    private void ShowQuestion(bool isSignedIn)
    {
        if (_isSignedIn != isSignedIn)
        {
            _isSignedIn = isSignedIn;
            _question.Children.Clear();
            _question.Children.Add(CreateText(isSignedIn
                ? "delete_all_progress_message"
                : "delete_all_progress_message_signed_out"));
            _question.Children.Add(CreateRow(RemovedGlyph, "delete_all_progress_removes_chapters"));
            _question.Children.Add(CreateRow(RemovedGlyph, "delete_all_progress_removes_plans"));
            _question.Children.Add(CreateRow(KeptGlyph, isSignedIn
                ? "delete_all_progress_keeps_account"
                : "delete_all_progress_keeps_preferences"));
            _question.Children.Add(_error);
        }
        Content = _question;
    }

    private void ShowProgress(bool isDone)
    {
        var text = CreateText(isDone ? "delete_all_progress_deleted" : "delete_all_progress_deleting");
        text.VerticalAlignment = VerticalAlignment.Center;
        AutomationProperties.SetLiveSetting(text, Microsoft.UI.Xaml.Automation.Peers.AutomationLiveSetting.Polite);
        FrameworkElement mark = isDone
            ? new FontIcon { FontSize = 20, Glyph = KeptGlyph }
            : new ProgressRing { Width = 24, Height = 24 };
        Content = new StackPanel { Orientation = Orientation.Horizontal, Spacing = 12, Children = { mark, text } };
    }

    private Grid CreateRow(string glyph, string name)
    {
        var text = CreateText(name);
        Grid.SetColumn(text, 1);
        return new Grid
        {
            ColumnSpacing = 12,
            ColumnDefinitions = { new() { Width = GridLength.Auto }, new() },
            Children = { new FontIcon { FontSize = 14, Glyph = glyph }, text },
        };
    }

    private TextBlock CreateText(string name) => new() { Text = _strings.Get(name), TextWrapping = TextWrapping.Wrap };
}
