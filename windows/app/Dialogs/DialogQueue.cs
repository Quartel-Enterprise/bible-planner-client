using System.Diagnostics;
using Microsoft.UI.Xaml;

namespace BiblePlanner.App.Dialogs;

/// <summary>Shows a dialog once the one before it is gone: WinUI throws when two are open.</summary>
public sealed class DialogQueue(FrameworkElement root)
{
    private Task _last = Task.CompletedTask;

    public void Show(RouteDialog dialog) => _last = ShowAfterAsync(_last, dialog);

    private async Task ShowAfterAsync(Task previous, RouteDialog dialog)
    {
        await previous;
        if (dialog.IsDismissed) return;
        dialog.XamlRoot = root.XamlRoot;
        // A dialog is outside the window's content, so it doesn't inherit the app's theme.
        dialog.RequestedTheme = root.RequestedTheme;
        try
        {
            await dialog.ShowAsync();
        }
        catch (Exception exception)
        {
            // Or the queue would fail every dialog after this one without showing any.
            Debug.WriteLine($"A dialog didn't show: {exception}");
        }
    }
}
