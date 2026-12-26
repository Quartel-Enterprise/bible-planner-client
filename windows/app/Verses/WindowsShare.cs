using System.Runtime.InteropServices;
using Windows.ApplicationModel.DataTransfer;

namespace BiblePlanner.App.Verses;

/// <summary>Windows' own share window.</summary>
internal static class WindowsShare
{
    /// <summary>Opens it over the window; false where Windows can't share.</summary>
    public static bool TryShow(nint window, string title, Action<DataPackage> fill)
    {
        if (!DataTransferManager.IsSupported()) return false;
        try
        {
            var manager = DataTransferManagerInterop.GetForWindow(window);
            void OnRequested(DataTransferManager sender, DataRequestedEventArgs args)
            {
                sender.DataRequested -= OnRequested;
                args.Request.Data.Properties.Title = title;
                fill(args.Request.Data);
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
