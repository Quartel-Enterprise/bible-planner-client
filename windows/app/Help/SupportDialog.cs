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
    private readonly TextBlock _to = new()
    {
        IsTextSelectionEnabled = true,
        TextWrapping = TextWrapping.Wrap,
        VerticalAlignment = VerticalAlignment.Center,
    };
    private readonly TextBlock _message = new() { TextWrapping = TextWrapping.Wrap, Visibility = Visibility.Collapsed };

    public SupportDialog(AppTexts texts, Func<object, Task> send)
    {
        (_texts, _send) = (texts, send);
        var strings = texts.Strings;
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
                    CreateAddress(strings.Get("contact_support_copy_email")),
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
        _to.Text = $"{_texts.Strings.Get("contact_support_email_to_label")}: {state.Email}";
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

    // Beside the address, since its name is too long for one of the dialog's buttons.
    private Grid CreateAddress(string copy)
    {
        var button = new Button
        {
            Style = (Style)Application.Current.Resources["RowButtonStyle"],
            Content = new FontIcon { FontSize = 16, Glyph = "\uE8C8" },
        };
        AutomationProperties.SetName(button, copy);
        ToolTipService.SetToolTip(button, copy);
        button.Click += async (_, _) => await _send(HelpEvents.CopySupportEmail);
        Grid.SetColumn(button, 1);
        return new Grid
        {
            ColumnSpacing = 8,
            ColumnDefinitions = { new ColumnDefinition { Width = GridLength.Auto }, new ColumnDefinition { Width = GridLength.Auto } },
            Children = { _to, button },
        };
    }

    private void Say(string name)
    {
        _message.Text = _texts.Strings.Get(name);
        _message.Visibility = Visibility.Visible;
    }
}
