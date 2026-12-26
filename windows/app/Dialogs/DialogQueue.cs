using Microsoft.UI.Xaml;

namespace BiblePlanner.App.Dialogs;

/// <summary>Shows a dialog once the one before it is gone: WinUI throws when two are open.</summary>
public sealed class DialogQueue(FrameworkElement root)
{
    private Task _last = Task.CompletedTask;
    private RouteDialog? _shown;

    /// <summary>Gives the open dialog the app's theme, which may be what it changes.</summary>
    public void ApplyTheme()
    {
        if (_shown is not null) _shown.RequestedTheme = root.RequestedTheme;
    }

    public void Show(RouteDialog dialog) => _last = ShowAfterAsync(_last, dialog);

    private async Task ShowAfterAsync(Task previous, RouteDialog dialog)
    {
        await previous;
        if (dialog.IsDismissed) return;
        dialog.XamlRoot = root.XamlRoot;
        // A dialog is outside the window's content, so it doesn't inherit the app's theme.
        dialog.RequestedTheme = root.RequestedTheme;
        _shown = dialog;
        try
        {
            await dialog.ShowAsync();
        }
        catch (Exception exception)
        {
            // Or the queue would fail every dialog after this one without showing any.
            AppLog.Write($"A dialog didn't show: {exception}");
        }
        finally
        {
            _shown = null;
        }
    }
}
