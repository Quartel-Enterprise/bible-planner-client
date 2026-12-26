using Microsoft.UI.Xaml.Controls;

namespace BiblePlanner.App.Dialogs;

/// <summary>
/// A dialog the shared code closes: an answer is sent to it, and the dialog stays until it says so. That way what
/// failed can ask again, and the dialog never goes while the shared code still has it.
/// </summary>
public abstract class RouteDialog : ContentDialog, IRouteOverlay
{
    private bool _isDismissed;
    private bool _isAnswered;

    protected RouteDialog() => Closing += OnClosing;

    /// <summary>Whether it was dismissed before its turn to show.</summary>
    public bool IsDismissed => _isDismissed;

    public bool Close() => false;

    public void Dismiss()
    {
        _isDismissed = true;
        Hide();
    }

    protected abstract Task ConfirmAsync();

    protected abstract Task CancelAsync();

    /// <summary>The dialog's second button. One that gives it no meaning is left by it, never stuck.</summary>
    protected virtual Task ChooseOtherAsync() => CancelAsync();

    /// <summary>For an answer given inside the dialog, which counts as one of its buttons does: only the first one.</summary>
    protected async Task AnswerAsync(Func<Task> answer)
    {
        if (_isAnswered) return;
        _isAnswered = true;
        await answer();
    }

    /// <summary>The answer failed, so it can be given again.</summary>
    protected void AskAgain() => _isAnswered = false;

    private async void OnClosing(ContentDialog sender, ContentDialogClosingEventArgs args)
    {
        if (_isDismissed) return;
        args.Cancel = true;
        // Escape and the buttons may both answer, and a second answer would reach the screen below.
        if (_isAnswered) return;
        _isAnswered = true;
        await (args.Result switch
        {
            ContentDialogResult.Primary => ConfirmAsync(),
            ContentDialogResult.Secondary => ChooseOtherAsync(),
            _ => CancelAsync(),
        });
    }
}
