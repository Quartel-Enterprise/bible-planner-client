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
    private readonly StackPanel _waiting;
    private readonly InfoBar _error = new() { Severity = InfoBarSeverity.Error, IsClosable = false };
    private string _termsUrl = "";
    private string _privacyUrl = "";

    public LoginDialog(AppStrings strings, Func<object, Task> send)
    {
        (_strings, _send) = (strings, send);
        Title = strings.Get("login_title");
        CloseButtonText = strings.Get("login_not_now");
        _waiting = new StackPanel
        {
            Orientation = Orientation.Horizontal,
            Spacing = 12,
            Visibility = Visibility.Collapsed,
            Children =
            {
                new ProgressRing { Width = 20, Height = 20 },
                new TextBlock { Text = strings.Get("windows_login_in_browser"), TextWrapping = TextWrapping.Wrap, MaxWidth = 300 },
            },
        };
        AutomationProperties.SetLiveSetting(_waiting.Children[1], AutomationLiveSetting.Polite);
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
        _waiting.Visibility = Visible.When(isWaiting);
        _error.IsOpen = state.Error is not null;
        _error.Message = state.Error switch
        {
            null => "",
            LoginError.CONNECTION => _strings.Get("login_error_connection"),
            LoginError.EMAIL_REQUIRED => _strings.Get("login_error_email_required"),
            _ => _strings.Get("login_error_try_again_later"),
        };
    }

    protected override Task ConfirmAsync() => CancelAsync();

    protected override Task CancelAsync() => _send(LoginEvents.Dismiss);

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
