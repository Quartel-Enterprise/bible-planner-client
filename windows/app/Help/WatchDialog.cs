using BiblePlanner.App.Dialogs;
using BiblePlanner.Client.Help;
using BiblePlanner.Client.Localization;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Automation.Peers;
using Microsoft.UI.Xaml.Controls;

namespace BiblePlanner.App.Help;

/// <summary>Takes the code a watch shows, to connect it to the account.</summary>
public sealed partial class WatchDialog : RouteDialog
{
    private readonly AppStrings _strings;
    private readonly Func<object, Task> _send;
    private readonly TextBlock _message = new() { TextWrapping = TextWrapping.Wrap, Visibility = Visibility.Collapsed };
    private readonly TextBox _code = new() { CharacterCasing = CharacterCasing.Upper, IsSpellCheckEnabled = false };
    private string _shownCode = "";

    public WatchDialog(AppStrings strings, Func<object, Task> send)
    {
        (_strings, _send) = (strings, send);
        Title = strings.Get("connect_watch_title");
        PrimaryButtonText = strings.Get("connect_watch_connect");
        CloseButtonText = strings.Get("sheet_close");
        DefaultButton = ContentDialogButton.Primary;
        IsPrimaryButtonEnabled = false;
        _code.Header = strings.Get("connect_watch_code_label");
        _code.TextChanged += OnCodeChanged;
        AutomationProperties.SetLiveSetting(_message, AutomationLiveSetting.Polite);
        Content = new StackPanel
        {
            Spacing = 12,
            Children =
            {
                new TextBlock { Text = strings.Get("connect_watch_description"), TextWrapping = TextWrapping.Wrap },
                _code,
                _message,
            },
        };
        Opened += (_, _) => _code.Focus(FocusState.Programmatic);
    }

    public void Update(WatchState state)
    {
        IsPrimaryButtonEnabled = state.CanConnect;
        // Not disabled, which would take the focus from it.
        _code.IsReadOnly = state.IsBusy;
        _message.Text = state.MessageName is { } name ? _strings.Get(name) : "";
        _message.Visibility = Visible.WithText(_message.Text);
        // A code refused can be tried again, and one on its way can be left; a watch connected closes this by itself.
        if (state.Status != WatchStatus.CONNECTED) AskAgain();
    }

    protected override Task ConfirmAsync() => _send(HelpEvents.ConnectWatch);

    protected override Task CancelAsync() => _send(HelpEvents.Cancel);

    // Shows what is sent, or a letter too many would look like part of the code.
    private async void OnCodeChanged(object sender, TextChangedEventArgs e)
    {
        var code = WatchCode.Read(_code.Text, _shownCode);
        if (code != _code.Text)
        {
            _code.Text = code;
            _code.SelectionStart = code.Length;
        }
        if (code == _shownCode) return;
        _shownCode = code;
        await _send(HelpEvents.ChangeWatchCode(code));
    }
}
