using Microsoft.UI.Dispatching;
using Microsoft.UI.Xaml.Controls.Primitives;

namespace BiblePlanner.App;

/// <summary>Tells when a menu opens, and when it closes with nothing picked.</summary>
public sealed class MenuReporter
{
    private bool _hasPicked;

    public MenuReporter(FlyoutBase menu, Func<Task> onOpened, Func<Task> onDismissed)
    {
        menu.Opened += async (_, _) =>
        {
            _hasPicked = false;
            await onOpened();
        };
        // The menu closes before the click of the option that closed it, so whether one was picked is known after both.
        menu.Closed += (_, _) => menu.DispatcherQueue.TryEnqueue(DispatcherQueuePriority.Low, async () =>
        {
            if (!_hasPicked) await onDismissed();
        });
    }

    public void Pick() => _hasPicked = true;
}
