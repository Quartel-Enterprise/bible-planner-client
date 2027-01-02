using System.Runtime.InteropServices;

namespace BiblePlanner.App.Downloads;

/// <summary>The bar over the app's button on the taskbar, which Windows draws.</summary>
internal sealed class TaskbarProgress(nint window)
{
    private const ulong Whole = 100;
    private readonly Lazy<ITaskbarList3?> _taskbar = new(Create);
    private ulong? _shown;

    /// <param name="progress">From 0 to 1, null for no bar.</param>
    public void Show(float? progress)
    {
        // A whole percent: a download tells far more steps than can be seen. Windows shows no bar at 0.
        ulong? percent = progress is { } value ? Math.Clamp((ulong)Math.Round(value * Whole), 1, Whole) : null;
        if (percent == _shown || _taskbar.Value is not { } taskbar) return;
        _shown = percent;
        if (percent is { } done) taskbar.SetProgressValue(window, done, Whole);
        else taskbar.SetProgressState(window, 0);
    }

    private static ITaskbarList3? Create()
    {
        try
        {
            var taskbar = (ITaskbarList3)(object)new TaskbarList();
            taskbar.HrInit();
            return taskbar;
        }
        catch (Exception exception) when (exception is COMException or InvalidCastException)
        {
            // A Windows with no taskbar, as a kiosk.
            AppLog.Write($"The taskbar shows no progress: {exception.Message}");
            return null;
        }
    }

    [ComImport, Guid("56FDF344-FD6D-11d0-958A-006097C9A090")]
    private sealed class TaskbarList;

    // Every method up to the last one used, in Windows' order. Each answers whether it worked, which changes nothing here.
    [ComImport, Guid("ea1afb91-9e28-4b86-90e9-9e9f8a5eefaf"), InterfaceType(ComInterfaceType.InterfaceIsIUnknown)]
    private interface ITaskbarList3
    {
        [PreserveSig] int HrInit();
        [PreserveSig] int AddTab(nint window);
        [PreserveSig] int DeleteTab(nint window);
        [PreserveSig] int ActivateTab(nint window);
        [PreserveSig] int SetActiveAlt(nint window);
        [PreserveSig] int MarkFullscreenWindow(nint window, [MarshalAs(UnmanagedType.Bool)] bool isFullScreen);
        [PreserveSig] int SetProgressValue(nint window, ulong completed, ulong total);
        [PreserveSig] int SetProgressState(nint window, int state);
    }
}
