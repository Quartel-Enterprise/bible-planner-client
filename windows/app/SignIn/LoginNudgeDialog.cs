using BiblePlanner.App.Dialogs;
using BiblePlanner.Client.Localization;
using BiblePlanner.Client.SignIn;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;

namespace BiblePlanner.App.SignIn;

/// <summary>Says a change is only on this device, and offers to sign in.</summary>
public sealed partial class LoginNudgeDialog : RouteDialog
{
    private readonly Func<object, Task> _send;
    private readonly CheckBox _dontShowAgain;

    public LoginNudgeDialog(AppStrings strings, Func<object, Task> send)
    {
        _send = send;
        Title = strings.Get("login_sync_nudge_title");
        PrimaryButtonText = strings.Get("login_sync_nudge_login");
        CloseButtonText = strings.Get("login_sync_nudge_not_now");
        DefaultButton = ContentDialogButton.Primary;
        _dontShowAgain = new CheckBox { Content = strings.Get("login_sync_nudge_dont_show_again") };
        _dontShowAgain.Click += async (_, _) => await send(LoginNudgeEvents.SetDontShowAgain(_dontShowAgain.IsChecked == true));
        // The way to never see it again.
        PassFirstFocusOver(_dontShowAgain);
        Content = new StackPanel
        {
            Spacing = 12,
            Children =
            {
                new TextBlock { Text = strings.Get("login_sync_nudge_message"), TextWrapping = TextWrapping.Wrap },
                _dontShowAgain,
            },
        };
    }

    public void Update(LoginNudgeState state) => _dontShowAgain.IsChecked = state.IsDontShowAgainOn;

    protected override Task ConfirmAsync() => _send(LoginNudgeEvents.Login);

    protected override Task CancelAsync() => _send(LoginNudgeEvents.Dismiss);
}
