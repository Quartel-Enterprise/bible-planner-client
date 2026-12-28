using Windows.Services.Store;
using WinRT.Interop;

namespace BiblePlanner.App;

/// <summary>The key by which the Microsoft Store vouches for the app to the server (get-windows-app-check).</summary>
internal static class StoreKey
{
    // The Store wants a name for the person, which the server has no use for: it isn't told who they are.
    private const string AnyUser = "bible-planner";

    // Given the window once, as the Store's own samples keep it: the next key, asked weeks later, reuses it.
    private static StoreContext? _store;

    /// <summary>Asks the Store for it, or answers null when it gives none.</summary>
    /// <param name="window">The app's window, without which the Store refuses a desktop app.</param>
    /// <param name="ticket">What the server lets the app ask with.</param>
    public static async Task<string?> RequestAsync(nint window, string ticket)
    {
        // The Store knows nothing of a run from the build's folder.
        if (!PackageIdentity.IsPackaged) return null;
        try
        {
            var key = await GetStore(window).GetCustomerCollectionsIdAsync(ticket, AnyUser);
            if (!string.IsNullOrEmpty(key)) return key;
            AppLog.Write("The Microsoft Store gave no key");
            return null;
        }
        catch (Exception exception)
        {
            // Only the episodes need it, and they say what is wrong.
            AppLog.Write($"The Microsoft Store failed to give a key: {exception.Message}");
            return null;
        }
    }

    // Only on the window's thread, so two requests never initialize it at once.
    private static StoreContext GetStore(nint window)
    {
        if (_store is null)
        {
            var store = StoreContext.GetDefault();
            InitializeWithWindow.Initialize(store, window);
            _store = store;
        }
        return _store;
    }
}
