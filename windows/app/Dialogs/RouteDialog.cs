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
    private List<Control>? _passedOver = [];

    protected RouteDialog()
    {
        Closing += OnClosing;
        GotFocus += (_, _) =>
        {
            foreach (var control in _passedOver ?? []) control.IsTabStop = true;
            _passedOver = null;
        };
    }

    /// <summary>Whether it was dismissed before its turn to show.</summary>
    public bool IsDismissed => _isDismissed;

    public bool Close() => false;

    public void Dismiss()
    {
        _isDismissed = true;
        Hide();
    }

    /// <summary>
    /// Windows gives the focus to the first thing inside a dialog that takes it, and to its highlighted button when none does.
    /// These wait until the focus is somewhere, for what the space bar must not press as the dialog opens.
    /// </summary>
    protected void PassFirstFocusOver(params Control[] controls)
    {
        // The dialog has it already, so what comes now can be reached at once.
        if (_passedOver is null) return;
        foreach (var control in controls) control.IsTabStop = false;
        _passedOver.AddRange(controls);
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
