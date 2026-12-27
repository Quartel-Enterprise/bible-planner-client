using BiblePlanner.App.Dialogs;
using BiblePlanner.Client.Localization;
using BiblePlanner.Client.Verses;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;

namespace BiblePlanner.App.Verses;

/// <summary>Asks whether the highlights made with a color go with it.</summary>
public sealed partial class DeleteColorDialog : RouteDialog
{
    private readonly Func<object, Task> _send;

    public DeleteColorDialog(AppStrings strings, Func<object, Task> send)
    {
        _send = send;
        Title = strings.Get("delete_highlight_color_title");
        CloseButtonText = strings.Get("delete_highlight_color_cancel");
        DefaultButton = ContentDialogButton.Close;
        // The dialog's own buttons would have no room for their texts.
        Content = new StackPanel
        {
            Spacing = 12,
            Children =
            {
                new TextBlock { Text = strings.Get("delete_highlight_color_message"), TextWrapping = TextWrapping.Wrap },
                CreateAnswer(strings.Get("delete_highlight_color_keep_highlights"), keepsHighlights: true),
                CreateAnswer(strings.Get("delete_highlight_color_and_highlights"), keepsHighlights: false),
            },
        };
    }

    protected override Task ConfirmAsync() => CancelAsync();

    protected override Task CancelAsync() => _send(DeleteColorEvents.Cancel);

    private Button CreateAnswer(string text, bool keepsHighlights)
    {
        var button = new Button { Content = text, HorizontalAlignment = HorizontalAlignment.Stretch };
        button.Click += async (_, _) => await AnswerAsync(() => _send(DeleteColorEvents.Delete(keepsHighlights)));
        return button;
    }
}
