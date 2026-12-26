using System.Runtime.InteropServices;
using BiblePlanner.Client;
using BiblePlanner.Client.Verses;
using Windows.ApplicationModel.DataTransfer;

namespace BiblePlanner.App.Verses;

/// <summary>Hands the verses to Windows' own share window, once they are ready.</summary>
/// <param name="window">The app's window, which the share window opens over.</param>
/// <param name="copy">What is done instead where Windows can't share.</param>
public sealed class VerseShare(nint window, string title, Func<object, Task> send, Action<string> copy) : IRouteOverlay
{
    private readonly LeaveOnce _dismiss = new(send, ShareVerseEvents.Dismiss, TimeProvider.System);
    private bool _isAsked;

    public async void Update(ShareVerseState state)
    {
        if (!state.IsReady || _isAsked) return;
        _isAsked = true;
        await send(ShareVerseEvents.ShareText);
    }

    public async void Handle(ShareVerseAction action)
    {
        if (action.Type != "shareText") return;
        if (!TryShare(action.Text)) copy(action.Text);
        // The window is Windows' from here on, and says nothing when it closes.
        await _dismiss.LeaveAsync();
    }

    public void Dismiss()
    {
    }

    public bool Close()
    {
        _ = _dismiss.LeaveAsync();
        return true;
    }

    private bool TryShare(string text)
    {
        if (!DataTransferManager.IsSupported()) return false;
        try
        {
            var manager = DataTransferManagerInterop.GetForWindow(window);
            void OnRequested(DataTransferManager sender, DataRequestedEventArgs args)
            {
                sender.DataRequested -= OnRequested;
                args.Request.Data.Properties.Title = title;
                args.Request.Data.SetText(text);
            }
            manager.DataRequested += OnRequested;
            DataTransferManagerInterop.ShowShareUIForWindow(window);
            return true;
        }
        catch (COMException exception)
        {
            AppLog.Write($"Windows couldn't share: {exception}");
            return false;
        }
    }
}
