using BiblePlanner.App.Dialogs;
using BiblePlanner.Client.App;
using BiblePlanner.Client.Help;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Controls;
using Windows.UI.ViewManagement;

namespace BiblePlanner.App.Help;

/// <summary>Writes to support: says what goes in the message, and stays for who has no email app to copy the address.</summary>
public sealed partial class SupportDialog : RouteDialog
{
    private const double LargestTextSideBySide = 1.3;

    private readonly AppTexts _texts;
    private readonly Func<object, Task> _send;
    private readonly TextBlock _description = new() { TextWrapping = TextWrapping.Wrap };
    private readonly TextBlock _header = new()
    {
        Style = (Style)Application.Current.Resources["BodyStrongTextBlockStyle"],
        TextWrapping = TextWrapping.Wrap,
    };
    private readonly StackPanel _details = new() { Spacing = 4 };
    private readonly SupportAddress _address;
    private readonly Grid _channels;
    private readonly StatusMessage _message;

    public SupportDialog(AppTexts texts, Func<object, Task> send)
    {
        (_texts, _send) = (texts, send);
        var strings = texts.Strings;
        _address = new SupportAddress(strings, () => _send(HelpEvents.CopySupportEmail));
        _message = new StatusMessage(strings);
        _channels = Channels(
            ChannelButton(strings.Get("contact_support_whatsapp"), new DrawnIcon { Drawing = Drawing.WhatsApp, Width = 18, Height = 18 }, () => _send(HelpEvents.OpenSupportWhatsApp)),
            ChannelButton(strings.Get("contact_support_email"), new FontIcon { FontSize = 16, Glyph = "\uE715" }, ConfirmAsync));
        PassFirstFocusOver(_address.CopyButton);
        Title = strings.Get("contact_support_title");
        CloseButtonText = strings.Get("sheet_close");
        Content = new ScrollViewer
        {
            Content = new StackPanel
            {
                Spacing = 12,
                Children =
                {
                    _description,
                    _address,
                    _header,
                    _details,
                    _channels,
                    _message,
                },
            },
        };
    }

    public void Update(SupportState state)
    {
        var strings = _texts.Strings;
        var hasWhatsApp = state.HasWhatsApp;
        _description.Text = strings.Get(hasWhatsApp ? "contact_support_channels_description" : "contact_support_description");
        _header.Text = strings.Get(hasWhatsApp ? "contact_support_message_diagnostics_header" : "contact_support_diagnostics_header");
        _address.Show(state.Email, hasWhatsApp ? "contact_support_address_label" : "contact_support_email_to_label");
        // Windows' own buttons of a dialog have no icon, so the two ways to write are inside it.
        _channels.Visibility = hasWhatsApp ? Visibility.Visible : Visibility.Collapsed;
        PrimaryButtonText = hasWhatsApp ? "" : strings.Get("contact_support_open_email");
        DefaultButton = hasWhatsApp ? ContentDialogButton.None : ContentDialogButton.Primary;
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
        if (action.IsWhatsApp)
        {
            if (!await Browser.OpenAsync(action.Url)) _message.Say("contact_support_whatsapp_not_opened");
        }
        else if (action.Url is { } url && !await Browser.WriteEmailAsync(url)) _message.Say("contact_support_no_email_app");
        if (action.Text is { } text && Copying.TryCopy(text)) _message.Say("contact_support_email_copied");
        AskAgain();
    }

    protected override Task ConfirmAsync() => _send(HelpEvents.WriteToSupport);

    protected override Task CancelAsync() => _send(HelpEvents.Cancel);

    private static Grid Channels(params Button[] buttons)
    {
        var grid = new Grid { ColumnSpacing = 8, RowSpacing = 8 };
        // One above the other with a large text, where half of the dialog would cut a name.
        var isStacked = new UISettings().TextScaleFactor > LargestTextSideBySide;
        foreach (var button in buttons)
        {
            if (isStacked)
            {
                Grid.SetRow(button, grid.RowDefinitions.Count);
                grid.RowDefinitions.Add(new RowDefinition { Height = GridLength.Auto });
            }
            else
            {
                Grid.SetColumn(button, grid.ColumnDefinitions.Count);
                grid.ColumnDefinitions.Add(new ColumnDefinition());
            }
            grid.Children.Add(button);
        }
        return grid;
    }

    private Button ChannelButton(string name, FrameworkElement icon, Func<Task> answer)
    {
        var button = new Button
        {
            Style = (Style)Application.Current.Resources["AccentButtonStyle"],
            HorizontalAlignment = HorizontalAlignment.Stretch,
            Content = new StackPanel
            {
                Orientation = Orientation.Horizontal,
                Spacing = 8,
                Children = { icon, new TextBlock { Text = name } },
            },
        };
        AutomationProperties.SetName(button, name);
        button.Click += async (_, _) => await AnswerAsync(answer);
        return button;
    }
}
