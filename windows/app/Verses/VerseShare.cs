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
    // Far longer than reading the verses takes.
    private static readonly TimeSpan ReadyTimeout = TimeSpan.FromSeconds(5);

    private readonly LeaveOnce _dismiss = new(send, ShareVerseEvents.Dismiss, TimeProvider.System);
    private bool _isAsked;
    private bool _isLeft;

    public void Update(ShareVerseState state)
    {
        if (!state.IsReady || _isAsked) return;
        _isAsked = true;
        Run(() => send(ShareVerseEvents.ShareText));
    }

    public void Handle(ShareVerseAction action)
    {
        if (action.Type != "shareText") return;
        if (!TryShare(action.Text)) copy(action.Text);
        // The window is Windows' from here on, and says nothing when it closes.
        Run(_dismiss.LeaveAsync);
    }

    /// <summary>Leaves by itself when the verses never get ready: nothing on screen would say what it waits for.</summary>
    public async void LeaveIfNeverReady()
    {
        await Task.Delay(ReadyTimeout);
        if (_isAsked || _isLeft) return;
        AppLog.Write("The verses to share never got ready");
        Run(_dismiss.LeaveAsync);
    }

    public void Dismiss() => _isLeft = true;

    public bool Close()
    {
        Run(_dismiss.LeaveAsync);
        return true;
    }

    // The process of the shared code may be gone, which the window tells by itself.
    private static async void Run(Func<Task> action)
    {
        try
        {
            await action();
        }
        catch (Exception exception)
        {
            AppLog.Write($"The share wasn't told: {exception}");
        }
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
