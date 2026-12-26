using BiblePlanner.App.Dialogs;
using BiblePlanner.Client.Localization;
using BiblePlanner.Client.SignIn;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;

namespace BiblePlanner.App.SignIn;

/// <summary>Asks to sign out, which first sends the last changes, and asks again when those couldn't be sent.</summary>
public sealed partial class LogoutDialog : RouteDialog
{
    private readonly AppStrings _strings;
    private readonly Func<object, Task> _send;
    private readonly TextBlock _message = new() { TextWrapping = TextWrapping.Wrap };
    private readonly ProgressBar _progress = new() { IsIndeterminate = true };
    private readonly InfoBar _error = new() { Severity = InfoBarSeverity.Error, IsClosable = false };
    private LogoutStatus _status;

    public LogoutDialog(AppStrings strings, Func<object, Task> send)
    {
        (_strings, _send) = (strings, send);
        DefaultButton = ContentDialogButton.Close;
        _error.Message = strings.Get("logout_error_message");
        Content = new StackPanel { Spacing = 16, Children = { _error, _message, _progress } };
        Update(new LogoutState(LogoutStatus.Asking));
    }

    public void Update(LogoutState state)
    {
        _status = state.Status;
        var isUnsynced = _status == LogoutStatus.Unsynced;
        var isBusy = _status is LogoutStatus.Syncing or LogoutStatus.EndingSession;
        Title = _strings.Get(isUnsynced ? "logout_pending_changes_error_title" : "logout_title");
        PrimaryButtonText = _strings.Get(isUnsynced ? "logout_sign_out_anyway" : "logout_confirm");
        IsPrimaryButtonEnabled = !isBusy;
        // There is no way back from a sign-out that started.
        CloseButtonText = isBusy ? "" : _strings.Get("logout_cancel");
        _message.Text = _strings.Get(_status switch
        {
            LogoutStatus.Syncing => "logout_syncing_progress",
            LogoutStatus.EndingSession => "logout_ending_session",
            LogoutStatus.Unsynced => "logout_pending_changes_error_message",
            _ => "logout_message",
        });
        _progress.Visibility = Visible.When(isBusy);
        if (isBusy) _error.IsOpen = false;
        else AskAgain();
    }

    public void ShowError()
    {
        _error.IsOpen = true;
        AskAgain();
    }

    protected override Task ConfirmAsync() =>
        _send(_status == LogoutStatus.Unsynced ? LogoutEvents.ConfirmUnsynced : LogoutEvents.Confirm);

    protected override Task CancelAsync() => _send(LogoutEvents.Cancel);
}
