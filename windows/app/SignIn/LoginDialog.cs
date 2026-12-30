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
    private readonly Grid _waiting;
    private readonly Button _reopen;
    private readonly InfoBar _error = new() { Severity = InfoBarSeverity.Error, IsClosable = false };
    private string _termsUrl = "";
    private string _privacyUrl = "";
    private readonly SignInPage _page = new();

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
        Content = new StackPanel { Spacing = 16, MinWidth = 340, Children = { _error, _providers, _waiting, CreateTerms() } };
    }

    public void Update(LoginState state)
    {
        (_termsUrl, _privacyUrl) = (state.TermsUrl, state.PrivacyUrl);
        if (_providers.Children.Count == 0)
        {
            foreach (var provider in state.Providers) _providers.Children.Add(CreateButton(provider));
        }
        var isWaiting = state.LoadingProvider is not null;
        foreach (var button in _providers.Children) ((Button)button).IsEnabled = !isWaiting;
        // Its button goes with the wait, and the focus it had would fall out of what the dialog offers.
        var hadFocus = !isWaiting && FocusWithin.Find(_reopen) is not null;
        _waiting.Visibility = Visible.When(isWaiting);
        if (hadFocus) (_providers.Children.FirstOrDefault() as Button)?.Focus(FocusState.Programmatic);
        _page.Update(state);
        ShowReopen();
        _error.IsOpen = state.Error is not null;
        _error.Message = state.Error switch
        {
            null => "",
            LoginError.CONNECTION => _strings.Get("login_error_connection"),
            LoginError.EMAIL_REQUIRED => _strings.Get("login_error_email_required"),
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

    private void ShowReopen() => _reopen.Visibility = Visible.When(_page.Address is not null);

    private Button CreateButton(LoginProvider provider)
    {
        var name = _strings.Get(provider == LoginProvider.APPLE ? "login_continue_with_apple" : "login_continue_with_google");
        var button = new Button
        {
            HorizontalAlignment = HorizontalAlignment.Stretch,
            Padding = new Thickness(16, 10, 16, 10),
            Content = new StackPanel
            {
                Orientation = Orientation.Horizontal,
                Spacing = 12,
                Children = { ProviderLogo.Of(provider), new TextBlock { Text = name, VerticalAlignment = VerticalAlignment.Center } },
            },
        };
        AutomationProperties.SetName(button, name);
        button.Click += async (_, _) =>
        {
            // Before the shared code answers, or a double click would open two pages.
            foreach (var other in _providers.Children) ((Button)other).IsEnabled = false;
            await _send(LoginEvents.SignIn(provider));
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
