using BiblePlanner.Client.Store;
using Windows.ApplicationModel;
using Windows.Services.Store;
using WinRT.Interop;

namespace BiblePlanner.App;

/// <summary>What the app asks the Microsoft Store, for the shared code. The Store knows nothing of a run from the build's folder.</summary>
internal static class MicrosoftStore
{
    // The Store wants a name for the person, which the server has no use for: it isn't told who they are.
    private const string AnyUser = "bible-planner";

    // Given the window once, as the Store's own samples keep it: the next request, made weeks later, reuses it.
    private static StoreContext? _store;

    private static bool _isAskingForReview;

    // What the last check that found an update found.
    private static IReadOnlyList<StorePackageUpdate> _found = [];

    // What was downloaded, which the install then takes: a check made meanwhile may find something else, or nothing.
    private static IReadOnlyList<StorePackageUpdate> _downloaded = [];

    /// <summary>
    /// What to answer the shared code, always something: whoever asked waits for it. An update isn't here, since the app has
    /// more to do for it (<see cref="DownloadUpdateAsync"/>).
    /// </summary>
    /// <param name="window">The app's window, without which the Store refuses a desktop app.</param>
    public static async Task<object> AnswerAsync(nint window, StoreRequest request) => request.Type switch
    {
        StoreRequest.Key => StoreAnswers.Key(request.Id, await RequestKeyAsync(window, request.Ticket!)),
        StoreRequest.Review => StoreAnswers.Review(request.Id, await RequestReviewAsync(window)),
        StoreRequest.CheckForUpdate => await CheckForUpdateAsync(window, request.Id),
        _ => throw new ArgumentException($"Not a request the app knows: {request.Type}"),
    };

    // The key by which the Store vouches for the app to the server (get-windows-app-check).
    private static async Task<string?> RequestKeyAsync(nint window, string ticket)
    {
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

    // Whether the Store's dialog came up. It ends when the person closes it, with a review or without one.
    private static async Task<bool> RequestReviewAsync(nint window)
    {
        // The shared code gives up on a request whose screen closed, while the Store still shows its dialog.
        if (!PackageIdentity.IsPackaged || _isAskingForReview) return false;
        _isAskingForReview = true;
        try
        {
            var result = await GetStore(window).RequestRateAndReviewAppAsync();
            if (result.Status is StoreRateAndReviewStatus.Succeeded or StoreRateAndReviewStatus.CanceledByUser) return true;
            AppLog.Write($"The Microsoft Store didn't ask for a review: {result.Status} {result.ExtendedError?.Message}");
            return false;
        }
        catch (Exception exception)
        {
            // Nobody waits for it on screen, and the next milestone asks again.
            AppLog.Write($"The Microsoft Store failed to ask for a review: {exception.Message}");
            return false;
        }
        finally
        {
            _isAskingForReview = false;
        }
    }

    // The Store looks for one every half an hour at most, and repeats its last answer to whoever asks sooner.
    private static async Task<object> CheckForUpdateAsync(nint window, int id)
    {
        if (!PackageIdentity.IsPackaged) return StoreAnswers.CheckForUpdate(id, StoreUpdateCheck.Failed, null);
        try
        {
            var found = await GetStore(window).GetAppAndOptionalStorePackageUpdatesAsync();
            if (found.Count == 0) return StoreAnswers.CheckForUpdate(id, StoreUpdateCheck.UpToDate, null);
            // Only one that finds something replaces it: right after a release the Store may answer either way, and a prompt
            // already up would then have nothing to download.
            _found = found;
            var (offered, running) = (ToVersion(found[0].Package), ToVersion(Package.Current));
            // Microsoft doesn't say which of the two the Store lists, which only an app it installed can show.
            AppLog.Write($"The Microsoft Store lists {offered} as an update of {running}");
            var version = StoreUpdate.VersionOf(offered, running);
            return StoreAnswers.CheckForUpdate(id, StoreUpdateCheck.Available, version);
        }
        catch (Exception exception)
        {
            AppLog.Write($"The Microsoft Store failed to look for an update: {exception.Message}");
            return StoreAnswers.CheckForUpdate(id, StoreUpdateCheck.Failed, null);
        }
    }

    /// <summary>Downloads the update last found. Windows asks the person first, and the app goes on meanwhile.</summary>
    public static async Task<StoreUpdateDownload> DownloadUpdateAsync(nint window)
    {
        _downloaded = _found;
        if (_downloaded.Count == 0) return StoreUpdateDownload.Failed;
        try
        {
            var result = await GetStore(window).RequestDownloadStorePackageUpdatesAsync(_downloaded);
            return DownloadOf(result.OverallState);
        }
        catch (Exception exception)
        {
            AppLog.Write($"The Microsoft Store failed to download the update: {exception.Message}");
            return StoreUpdateDownload.Failed;
        }
    }

    /// <summary>
    /// Installs what was downloaded, for which Windows asks the person and closes the app. It only returns when that didn't
    /// happen.
    /// </summary>
    /// <returns>Whether it failed, instead of being declined.</returns>
    public static async Task<bool> InstallUpdateAsync(nint window)
    {
        try
        {
            var result = await GetStore(window).RequestDownloadAndInstallStorePackageUpdatesAsync(_downloaded);
            return DownloadOf(result.OverallState) == StoreUpdateDownload.Failed;
        }
        catch (Exception exception)
        {
            AppLog.Write($"The Microsoft Store failed to install the update: {exception.Message}");
            return true;
        }
    }

    private static StoreUpdateDownload DownloadOf(StorePackageUpdateState state)
    {
        if (state == StorePackageUpdateState.Completed) return StoreUpdateDownload.Downloaded;
        if (state == StorePackageUpdateState.Canceled) return StoreUpdateDownload.Declined;
        // Little battery and a network that costs money included.
        AppLog.Write($"The Microsoft Store didn't finish the update: {state}");
        return StoreUpdateDownload.Failed;
    }

    private static Version ToVersion(Package package)
    {
        var version = package.Id.Version;
        return new Version(version.Major, version.Minor, version.Build, version.Revision);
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
