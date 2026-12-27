using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;

namespace BiblePlanner.App.Dialogs;

/// <summary>A title, a message and two answers, or one: without a confirm or, for one Escape also leaves, without a cancel.</summary>
public sealed partial class QuestionDialog : RouteDialog
{
    private readonly Func<Task> _onConfirm;
    private readonly Func<Task> _onCancel;

    public QuestionDialog(
        string title,
        string message,
        string? confirm,
        string? cancel,
        Func<Task> onConfirm,
        Func<Task> onCancel)
    {
        (_onConfirm, _onCancel) = (onConfirm, onCancel);
        Title = title;
        Content = new TextBlock { Text = message, TextWrapping = TextWrapping.Wrap };
        PrimaryButtonText = confirm ?? "";
        CloseButtonText = cancel ?? "";
        DefaultButton = cancel is null ? ContentDialogButton.Primary : ContentDialogButton.Close;
    }

    /// <summary>While the answer is being carried out; it asks again if that failed.</summary>
    public void SetBusy(bool isBusy)
    {
        IsPrimaryButtonEnabled = !isBusy;
        if (!isBusy) AskAgain();
    }

    protected override Task ConfirmAsync() => _onConfirm();

    protected override Task CancelAsync() => _onCancel();
}
