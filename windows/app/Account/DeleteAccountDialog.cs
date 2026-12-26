using BiblePlanner.App.Dialogs;
using BiblePlanner.Client.Account;
using BiblePlanner.Client.Localization;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Automation.Peers;
using Microsoft.UI.Xaml.Controls;

namespace BiblePlanner.App.Account;

/// <summary>Deletes the account for good, once a word was typed to confirm it.</summary>
public sealed partial class DeleteAccountDialog : RouteDialog
{
    private readonly AppStrings _strings;
    private readonly Func<object, Task> _send;
    private readonly StackPanel _question = new() { Spacing = 12 };
    private readonly InfoBar _error = new() { Severity = InfoBarSeverity.Error, IsClosable = false };
    private readonly InfoBar _subscription = new() { Severity = InfoBarSeverity.Warning, IsClosable = false };
    private readonly TextBox _keyword = new();
    private readonly TextBlock _progressText = new() { TextWrapping = TextWrapping.Wrap };
    private readonly ProgressBar _progress = new() { IsIndeterminate = true };
    private readonly StackPanel _working;

    public DeleteAccountDialog(AppStrings strings, Func<object, Task> send)
    {
        (_strings, _send) = (strings, send);
        Title = strings.Get("delete_account_title");
        PrimaryButtonText = strings.Get("delete_account_confirm");
        DefaultButton = ContentDialogButton.Close;
        IsPrimaryButtonEnabled = false;
        _error.Message = strings.Get("delete_account_error_message");
        TextBlock Text(string name) => new() { Text = strings.Get(name), TextWrapping = TextWrapping.Wrap };
        _question.Children.Add(_error);
        _question.Children.Add(Text("delete_account_message"));
        foreach (var removed in new[] { "progress", "notes", "preferences" })
        {
            _question.Children.Add(new TextBlock
            {
                Text = $"•  {strings.Get($"delete_account_removes_{removed}")}",
                TextWrapping = TextWrapping.Wrap,
            });
        }
        _question.Children.Add(_subscription);
        _question.Children.Add(Text("delete_account_servers_note"));
        _question.Children.Add(_keyword);
        _keyword.TextChanged += async (_, _) => await _send(DeleteAccountEvents.ChangeText(_keyword.Text));
        AutomationProperties.SetLiveSetting(_progressText, AutomationLiveSetting.Polite);
        _working = new StackPanel { Spacing = 12, Children = { _progressText, _progress } };
        Content = new ScrollViewer { Content = new Grid { Children = { _question, _working } } };
        Update(new DeleteAccountState(DeleteAccountStatus.Asking, null, false, false, null));
    }

    public void Update(DeleteAccountState state)
    {
        var isAsking = state.Status == DeleteAccountStatus.Asking;
        _question.Visibility = Visible.When(isAsking);
        _working.Visibility = Visible.WhenNot(isAsking);
        _progress.Visibility = Visible.When(state.Status != DeleteAccountStatus.Deleted);
        _progressText.Text = _strings.Get(state.Status switch
        {
            DeleteAccountStatus.ClosingAccount => "delete_account_closing",
            DeleteAccountStatus.Deleted => "delete_account_deleted",
            _ => "delete_account_deleting_data",
        });
        _keyword.Header = state.Keyword is { } keyword ? _strings.Get("delete_account_confirmation_label", keyword) : "";
        _subscription.IsOpen = state.IsPro;
        _subscription.Message = _strings.Get("delete_account_subscription_warning", _strings.Get(state.Store switch
        {
            PurchaseStore.PLAY_STORE => "delete_account_store_google_play",
            PurchaseStore.APP_STORE => "delete_account_store_app_store",
            _ => "delete_account_store_web",
        }));
        IsPrimaryButtonEnabled = isAsking && state.IsConfirmEnabled;
        // There is no way back from a deletion that started.
        CloseButtonText = isAsking ? _strings.Get("delete_account_cancel") : "";
        if (isAsking) AskAgain();
        else _error.IsOpen = false;
    }

    public void ShowError() => _error.IsOpen = true;

    protected override Task ConfirmAsync() => _send(DeleteAccountEvents.Confirm);

    protected override Task CancelAsync() => _send(DeleteAccountEvents.Cancel);
}
