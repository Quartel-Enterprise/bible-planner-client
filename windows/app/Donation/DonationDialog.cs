using BiblePlanner.App.Dialogs;
using BiblePlanner.Client.Donation;
using BiblePlanner.Client.Localization;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Automation.Peers;
using Microsoft.UI.Xaml.Controls;

namespace BiblePlanner.App.Donation;

/// <summary>The ways to give: addresses to copy, a code for a bank's app and GitHub's page.</summary>
public sealed partial class DonationDialog : RouteDialog
{
    private readonly AppStrings _strings;
    private readonly Func<object, Task> _send;
    private readonly StackPanel _sections = new() { Spacing = 8 };
    private readonly Dictionary<DonationSection, Expander> _expanders = [];
    private readonly Dictionary<DonationType, FontIcon> _copyIcons = [];
    private readonly TextBlock _copied = new()
    {
        Style = (Style)Application.Current.Resources["SecondaryTextStyle"],
        Visibility = Visibility.Collapsed,
    };
    private DonationState? _state;
    // The shared state says it before the text is in the clipboard, which another program may hold.
    private bool _hasCopied;

    public DonationDialog(AppStrings strings, Func<object, Task> send)
    {
        (_strings, _send) = (strings, send);
        Title = strings.Get("donation_title");
        CloseButtonText = strings.Get("sheet_close");
        DefaultButton = ContentDialogButton.Close;
        AutomationProperties.SetLiveSetting(_copied, AutomationLiveSetting.Polite);
        Content = new ScrollViewer
        {
            Content = new StackPanel
            {
                Spacing = 16,
                Children =
                {
                    new TextBlock { Text = strings.Get("donation_description"), TextWrapping = TextWrapping.Wrap },
                    _sections,
                    _copied,
                },
            },
        };
    }

    public void Update(DonationState state)
    {
        _state = state;
        // They never change while it is open, only what is expanded and copied does.
        if (_sections.Children.Count == 0)
        {
            foreach (var section in state.Sections) _sections.Children.Add(CreateSection(section));
        }
        foreach (var section in state.Sections)
        {
            if (_expanders.TryGetValue(section.Kind, out var expander)) expander.IsExpanded = section.IsExpanded;
        }
        if (state.Copied is null) _hasCopied = false;
        DrawCopied();
    }

    public async void Handle(DonationAction action)
    {
        if (action.Url is { } url) await Browser.OpenAsync(url);
        if (action.Text is not { } text) return;
        _hasCopied = Copying.TryCopy(text);
        DrawCopied();
        // The same event again takes the shared code's word back, so the next click copies. Found by its text: the state
        // that says which one it was may still be on the way, and would name the one copied before.
        if (!_hasCopied && TypeOf(text) is { } failed) await _send(DonationEvents.Copy(failed));
    }

    private DonationType? TypeOf(string text) =>
        _state?.Sections.SelectMany(section => section.Addresses).FirstOrDefault(address => address.Address == text)?.Type;

    private void DrawCopied()
    {
        var copied = _hasCopied ? _state?.Copied : null;
        foreach (var (type, icon) in _copyIcons) icon.Glyph = type == copied ? "\uE73E" : "\uE8C8";
        _copied.Text = copied is null ? "" : _strings.Get("donation_address_copied");
        _copied.Visibility = Visible.WithText(_copied.Text);
    }

    protected override Task ConfirmAsync() => CancelAsync();

    protected override Task CancelAsync() => _send(DonationEvents.Close);

    private FrameworkElement CreateSection(DonationSectionState section)
    {
        var header = new StackPanel
        {
            Padding = new Thickness(0, 8, 0, 8),
            Children =
            {
                new TextBlock { Text = section.Title(_strings) },
                new TextBlock
                {
                    Text = section.Description(_strings),
                    Style = (Style)Application.Current.Resources["SecondaryTextStyle"],
                },
            },
        };
        var name = $"{section.Title(_strings)}, {section.Description(_strings)}";
        if (section.Addresses.Count == 0)
        {
            var link = new Button
            {
                Content = header,
                HorizontalAlignment = HorizontalAlignment.Stretch,
                HorizontalContentAlignment = HorizontalAlignment.Left,
                Padding = new Thickness(16, 0, 16, 0),
            };
            AutomationProperties.SetName(link, name);
            link.Click += async (_, _) => await _send(DonationEvents.Toggle(section.Kind));
            return link;
        }
        var content = new StackPanel { Spacing = 12 };
        foreach (var address in section.Addresses) content.Children.Add(CreateAddress(address));
        if (section.Kind == DonationSection.PIX)
        {
            var code = new Button { Content = _strings.Get("donation_pix_qr_code") };
            code.Click += async (_, _) => await _send(DonationEvents.OpenPixQr);
            content.Children.Add(code);
        }
        var expander = _expanders[section.Kind] = new Expander
        {
            Header = header,
            Content = content,
            HorizontalAlignment = HorizontalAlignment.Stretch,
            HorizontalContentAlignment = HorizontalAlignment.Stretch,
        };
        AutomationProperties.SetName(expander, name);
        // Only what the person did: the shared state expands it too.
        expander.Expanding += async (_, _) => await ToggleAsync(section.Kind, isExpanded: true);
        expander.Collapsed += async (_, _) => await ToggleAsync(section.Kind, isExpanded: false);
        return expander;
    }

    private Task ToggleAsync(DonationSection kind, bool isExpanded) =>
        _state?.Sections.FirstOrDefault(section => section.Kind == kind)?.IsExpanded == isExpanded
            ? Task.CompletedTask
            : _send(DonationEvents.Toggle(kind));

    private Grid CreateAddress(DonationAddressState address)
    {
        var title = address.Title(_strings);
        var icon = _copyIcons[address.Type] = new FontIcon { FontSize = 16 };
        var copy = new Button { Content = icon, VerticalAlignment = VerticalAlignment.Center };
        Labels.Set(copy, $"{_strings.Get("verse_selection_copy")}, {title}");
        copy.Click += async (_, _) => await _send(DonationEvents.Copy(address.Type));
        var texts = new StackPanel
        {
            Children =
            {
                new TextBlock { Text = title },
                new TextBlock
                {
                    Text = address.Address,
                    IsTextSelectionEnabled = true,
                    Style = (Style)Application.Current.Resources["SecondaryTextStyle"],
                    TextWrapping = TextWrapping.Wrap,
                },
            },
        };
        Grid.SetColumn(copy, 1);
        return new Grid
        {
            ColumnSpacing = 12,
            ColumnDefinitions =
            {
                new ColumnDefinition { Width = new GridLength(1, GridUnitType.Star) },
                new ColumnDefinition { Width = GridLength.Auto },
            },
            Children = { texts, copy },
        };
    }
}
