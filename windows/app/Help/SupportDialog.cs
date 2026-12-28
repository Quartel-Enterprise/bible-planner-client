using BiblePlanner.App.Dialogs;
using BiblePlanner.Client.App;
using BiblePlanner.Client.Help;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Automation.Peers;
using Microsoft.UI.Xaml.Controls;

namespace BiblePlanner.App.Help;

/// <summary>Writes to support: says what goes in the message, and stays for who has no email app to copy the address.</summary>
public sealed partial class SupportDialog : RouteDialog
{
    private readonly AppTexts _texts;
    private readonly Func<object, Task> _send;
    private readonly StackPanel _details = new() { Spacing = 4 };
    private readonly SupportAddress _address;
    private readonly TextBlock _message = new() { TextWrapping = TextWrapping.Wrap, Visibility = Visibility.Collapsed };

    public SupportDialog(AppTexts texts, Func<object, Task> send)
    {
        (_texts, _send) = (texts, send);
        var strings = texts.Strings;
        _address = new SupportAddress(strings, () => _send(HelpEvents.CopySupportEmail));
        Title = strings.Get("contact_support_title");
        PrimaryButtonText = strings.Get("contact_support_open_email");
        CloseButtonText = strings.Get("sheet_close");
        DefaultButton = ContentDialogButton.Primary;
        AutomationProperties.SetLiveSetting(_message, AutomationLiveSetting.Polite);
        Content = new ScrollViewer
        {
            Content = new StackPanel
            {
                Spacing = 12,
                Children =
                {
                    new TextBlock { Text = strings.Get("contact_support_description"), TextWrapping = TextWrapping.Wrap },
                    _address,
                    new TextBlock
                    {
                        Text = strings.Get("contact_support_diagnostics_header"),
                        Style = (Style)Application.Current.Resources["BodyStrongTextBlockStyle"],
                        TextWrapping = TextWrapping.Wrap,
                    },
                    _details,
                    _message,
                },
            },
        };
    }

    public void Update(SupportState state)
    {
        _address.Show(state.Email);
        _details.Children.Clear();
        foreach (var (name, value) in state.Details(_texts))
        {
            _details.Children.Add(new TextBlock
            {
                Text = $"{name}: {value}",
                Style = (Style)Application.Current.Resources["SecondaryTextStyle"],
                TextWrapping = TextWrapping.Wrap,
            });
        }
    }

    public async void Handle(SupportAction action)
    {
        if (action.Url is { } url && !await Browser.WriteEmailAsync(url)) Say("contact_support_no_email_app");
        if (action.Text is { } text && Copying.TryCopy(text)) Say("contact_support_email_copied");
        AskAgain();
    }

    protected override Task ConfirmAsync() => _send(HelpEvents.WriteToSupport);

    protected override Task CancelAsync() => _send(HelpEvents.Cancel);

    private void Say(string name)
    {
        _message.Text = _texts.Strings.Get(name);
        _message.Visibility = Visibility.Visible;
    }
}
