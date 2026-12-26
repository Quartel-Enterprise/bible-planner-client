using BiblePlanner.Client.Dialogs;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;

namespace BiblePlanner.App.Dialogs;

/// <summary>A title, a message and two answers, or one when there is nothing to confirm.</summary>
public sealed partial class QuestionDialog : RouteDialog
{
    private readonly Func<object, Task> _send;

    public QuestionDialog(string title, string message, string? confirm, string cancel, Func<object, Task> send)
    {
        _send = send;
        Title = title;
        Content = new TextBlock { Text = message, TextWrapping = TextWrapping.Wrap };
        PrimaryButtonText = confirm ?? "";
        CloseButtonText = cancel;
        DefaultButton = ContentDialogButton.Close;
    }

    protected override Task ConfirmAsync() => _send(DialogEvents.Confirm);

    protected override Task CancelAsync() => _send(DialogEvents.Cancel);
}
