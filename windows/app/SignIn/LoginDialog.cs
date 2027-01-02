using BiblePlanner.App.Dialogs;
using BiblePlanner.Client.Localization;
using BiblePlanner.Client.SignIn;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Automation.Peers;
using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Documents;

namespace BiblePlanner.App.SignIn;

/// <summary>
/// Signs in with an account of Google's or Apple's, on their page in the browser. The shared code takes the dialog off once
/// the browser is back with the session.
/// </summary>
public sealed partial class LoginDialog : RouteDialog
{
    private readonly AppStrings _strings;
    private readonly Func<object, Task> _send;
    private readonly StackPanel _providers = new() { Spacing = 8 };
    // Only a run from a checkout that has the test accounts' secret gets any, so an installed app never shows these.
    private readonly StackPanel _testAccounts = new() { Spacing = 8, Visibility = Visibility.Collapsed };
    private readonly Dictionary<TestAccount, ProgressRing> _testAccountRings = new();
    private readonly Grid _waiting;
    private readonly Button _reopen;
    private readonly InfoBar _error = new() { Severity = InfoBarSeverity.Error, IsClosable = false };
    private string _termsUrl = "";
    private string _privacyUrl = "";
    private readonly SignInPage _page = new();
    // The sign-in button last clicked, which gets the focus back when its sign-in fails.
    private Button? _clicked;

    public LoginDialog(AppStrings strings, Func<object, Task> send)
    {
        (_strings, _send) = (strings, send);
        Title = strings.Get("login_title");
        CloseButtonText = strings.Get("login_not_now");
        var text = new TextBlock
        {
            Text = strings.Get("windows_login_in_browser"),
            TextWrapping = TextWrapping.Wrap,
            VerticalAlignment = VerticalAlignment.Center,
        };
        AutomationProperties.SetLiveSetting(text, AutomationLiveSetting.Polite);
        _reopen = new Button
        {
            Content = strings.Get("windows_reopen_page"),
            // Its own and not the row's, which would keep the room while there is no button.
            Margin = new Thickness(12, 0, 0, 0),
            VerticalAlignment = VerticalAlignment.Center,
            Visibility = Visibility.Collapsed,
        };
        _reopen.Click += async (_, _) => await Browser.OpenAsync(_page.Address);
        Grid.SetColumn(text, 1);
        Grid.SetColumn(_reopen, 2);
        _waiting = new Grid
        {
            ColumnDefinitions = { new() { Width = GridLength.Auto }, new(), new() { Width = GridLength.Auto } },
            Visibility = Visibility.Collapsed,
            Children = { new ProgressRing { Width = 20, Height = 20, Margin = new Thickness(0, 0, 12, 0) }, text, _reopen },
        };
        Content = new StackPanel { Spacing = 16, MinWidth = 340, Children = { _error, _providers, _testAccounts, _waiting, CreateTerms() } };
    }

    public void Update(LoginState state)
    {
        (_termsUrl, _privacyUrl) = (state.TermsUrl, state.PrivacyUrl);
        if (_providers.Children.Count == 0)
        {
            foreach (var provider in state.Providers) _providers.Children.Add(CreateButton(provider));
        }
        if (_testAccounts.Children.Count == 0)
        {
            foreach (var account in state.TestAccounts) _testAccounts.Children.Add(CreateButton(account));
            _testAccounts.Visibility = Visible.When(state.TestAccounts.Count > 0);
        }
        var isWaiting = state.LoadingProvider is not null;
        // One sign-in at a time, whatever starts it: two would race for the session.
        SetSignInEnabled(!state.IsSigningIn);
        foreach (var (account, ring) in _testAccountRings) ring.Visibility = Visible.When(account == state.LoadingTestAccount);
        // Its button goes with the wait, and the focus it had would fall out of what the dialog offers.
        var hadFocus = !isWaiting && FocusWithin.Find(_reopen) is not null;
        _waiting.Visibility = Visible.When(isWaiting);
        if (hadFocus) (_providers.Children.FirstOrDefault() as Button)?.Focus(FocusState.Programmatic);
        _page.Update(state);
        ShowReopen();
        _error.IsOpen = state.Error is not null;
        // Turning the button off took its focus away, and Enter would then close the dialog instead of trying again.
        if (state.Error is not null && !state.IsSigningIn)
        {
            _clicked?.Focus(FocusState.Programmatic);
            _clicked = null;
        }
        _error.Message = state.Error switch
        {
            null => "",
            LoginError.CONNECTION => _strings.Get("login_error_connection"),
            LoginError.EMAIL_REQUIRED => _strings.Get("login_error_email_required"),
            LoginError.SERVER => _strings.Get("login_error_server"),
            LoginError.UNCONFIRMED => _strings.Get("login_error_unconfirmed"),
            LoginError.SLOW_NETWORK => _strings.Get("login_error_slow_network"),
            LoginError.CAPTIVE_PORTAL => _strings.Get("login_error_captive_portal"),
            LoginError.WRONG_CLOCK => _strings.Get("windows_login_error_wrong_clock"),
            _ => _strings.Get("login_error_try_again_later"),
        };
    }

    /// <summary>Opens the provider's page, and offers it again while the sign-in waits for it.</summary>
    public async Task OpenPageAsync(string url)
    {
        _page.Open(url);
        ShowReopen();
        await Browser.OpenAsync(url);
    }

    protected override Task ConfirmAsync() => CancelAsync();

    protected override Task CancelAsync() => _send(LoginEvents.Dismiss);

    private void SetSignInEnabled(bool isEnabled)
    {
        foreach (var button in _providers.Children.Concat(_testAccounts.Children)) ((Button)button).IsEnabled = isEnabled;
    }

    private void ShowReopen() => _reopen.Visibility = Visible.When(_page.Address is not null);

    private Button CreateButton(LoginProvider provider) => CreateSignInButton(
        _strings.Get(provider == LoginProvider.APPLE ? "login_continue_with_apple" : "login_continue_with_google"),
        ProviderLogo.Of(provider),
        LoginEvents.SignIn(provider));

    private Button CreateButton(TestAccount account)
    {
        // Shown on the account that is signing in, which has no page in the browser to wait for.
        var ring = new ProgressRing { Width = 16, Height = 16, Visibility = Visibility.Collapsed };
        _testAccountRings[account] = ring;
        return CreateSignInButton(
            _strings.Get(account == TestAccount.PRO ? "login_test_account_pro" : "login_test_account_free"),
            ring,
            LoginEvents.SignInToTestAccount(account));
    }

    private Button CreateSignInButton(string name, UIElement icon, object signIn)
    {
        var button = new Button
        {
            HorizontalAlignment = HorizontalAlignment.Stretch,
            Padding = new Thickness(16, 10, 16, 10),
            Content = new StackPanel
            {
                Orientation = Orientation.Horizontal,
                Spacing = 12,
                Children = { icon, new TextBlock { Text = name, VerticalAlignment = VerticalAlignment.Center } },
            },
        };
        AutomationProperties.SetName(button, name);
        button.Click += async (_, _) =>
        {
            // Before the shared code answers, or a double click would start two sign-ins.
            SetSignInEnabled(false);
            _clicked = button;
            await _send(signIn);
        };
        return button;
    }

    // "By continuing, you agree to our Terms of Service and Privacy Policy."
    private TextBlock CreateTerms()
    {
        Hyperlink Link(string name, Func<string> url)
        {
            var link = new Hyperlink { Inlines = { new Run { Text = _strings.Get(name) } } };
            link.Click += async (_, _) => await Browser.OpenAsync(url());
            return link;
        }
        // Android breaks the line before the second link; here the text wraps where it fits.
        Run Text(string name) => new() { Text = _strings.Get(name).ReplaceLineEndings(" ") };
        return new TextBlock
        {
            Style = (Style)Application.Current.Resources["CaptionTextBlockStyle"],
            TextWrapping = TextWrapping.Wrap,
            Inlines =
            {
                Text("login_terms_agreement_part_1"),
                Link("login_terms_of_service", () => _termsUrl),
                Text("login_terms_agreement_part_2"),
                Link("login_privacy_policy", () => _privacyUrl),
                Text("login_terms_agreement_part_3"),
            },
        };
    }
}
