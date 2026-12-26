using BiblePlanner.App.Dialogs;
using BiblePlanner.Client;
using BiblePlanner.Client.Localization;
using BiblePlanner.Client.Verses;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;

namespace BiblePlanner.App.Verses;

/// <summary>How to share the verses: as text, through Windows' own share window, or as an image, which is another page.</summary>
/// <remarks>Its buttons are in the content, since each one says what it does under its name.</remarks>
public sealed partial class ShareDialog : RouteDialog
{
    private readonly Func<object, Task> _send;
    private readonly Action<string> _shareText;
    private readonly TextBlock _reference = new() { TextWrapping = TextWrapping.Wrap };
    private readonly StackPanel _options = new() { Spacing = 8 };
    // A second way back would reach the page under the dialog.
    private readonly LeaveOnce _dismiss;
    private bool _isChosen;
    private bool _isImageChosen;
    private bool _isReady;

    public ShareDialog(AppStrings strings, Func<object, Task> send, Action<string> shareText)
    {
        (_send, _shareText) = (send, shareText);
        _dismiss = new LeaveOnce(send, ShareVerseEvents.Dismiss, TimeProvider.System);
        Title = strings.Get("share_verse_title");
        CloseButtonText = strings.Get("annotations_cancel");
        _options.Children.Add(CreateOption(
            "\uE8D2",
            strings.Get("share_verse_as_text"),
            strings.Get("share_verse_as_text_description"),
            ShareVerseEvents.ShareText));
        _options.Children.Add(CreateOption(
            "\uE8B9",
            strings.Get("share_verse_as_image"),
            strings.Get("share_verse_as_image_description"),
            ShareVerseEvents.ShareImage));
        Content = new StackPanel { Spacing = 12, Children = { _reference, _options } };
        ShowOptions();
    }

    public void Update(ShareVerseState state)
    {
        _reference.Text = state.Reference;
        _reference.Visibility = Visible.WithText(state.Reference);
        _isReady = state.IsReady;
        ShowOptions();
    }

    public async void Handle(ShareVerseAction action)
    {
        if (action.Type != "shareText") return;
        _shareText(action.Text);
        // The window is Windows' from here on, and says nothing when it closes.
        await TellAsync(_dismiss.LeaveAsync);
    }

    protected override Task ConfirmAsync() => CancelAsync();

    // Once the image was chosen its page is on the way, which the way back would close instead.
    protected override Task CancelAsync() => _isImageChosen ? Task.CompletedTask : TellAsync(_dismiss.LeaveAsync);

    private Button CreateOption(string glyph, string name, string description, object chosen)
    {
        var button = new Button
        {
            Padding = new Thickness(16, 12, 16, 12),
            HorizontalAlignment = HorizontalAlignment.Stretch,
            HorizontalContentAlignment = HorizontalAlignment.Left,
            Content = new StackPanel
            {
                Orientation = Orientation.Horizontal,
                Spacing = 16,
                Children =
                {
                    new FontIcon { Glyph = glyph, FontSize = 20 },
                    new StackPanel
                    {
                        Children =
                        {
                            new TextBlock { Text = name },
                            new TextBlock
                            {
                                Text = description,
                                Style = (Style)Application.Current.Resources["CaptionTextBlockStyle"],
                                Opacity = 0.7,
                                TextWrapping = TextWrapping.Wrap,
                                MaxWidth = 360,
                            },
                        },
                    },
                },
            },
        };
        Microsoft.UI.Xaml.Automation.AutomationProperties.SetName(button, name);
        Microsoft.UI.Xaml.Automation.AutomationProperties.SetHelpText(button, description);
        button.Click += async (_, _) =>
        {
            // The shared code answers a moment later, and a second click would share twice.
            _isChosen = true;
            _isImageChosen = chosen == ShareVerseEvents.ShareImage;
            ShowOptions();
            if (await TellAsync(() => _send(chosen))) return;
            // It never reached the shared code, so it can be chosen again, or cancelled.
            (_isChosen, _isImageChosen) = (false, false);
            ShowOptions();
            AskAgain();
        };
        return button;
    }

    private void ShowOptions()
    {
        foreach (var option in _options.Children) ((Button)option).IsEnabled = _isReady && !_isChosen;
    }

    private static async Task<bool> TellAsync(Func<Task> tell)
    {
        try
        {
            await tell();
            return true;
        }
        catch (Exception exception)
        {
            // The process of the shared code may be gone, which the window tells by itself.
            AppLog.Write($"The share wasn't told: {exception}");
            return false;
        }
    }
}
