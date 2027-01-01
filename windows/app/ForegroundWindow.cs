using System.Runtime.InteropServices;

namespace BiblePlanner.App;

/// <summary>Brings the app over the other programs, which Windows only lets one the person just used do.</summary>
internal static class ForegroundWindow
{
    /// <summary>Lets another process, the app already open, come to the front in this one's place.</summary>
    public static void Allow(uint processId) => AllowSetForegroundWindow(processId);

    public static void Show(nint window) => SetForegroundWindow(window);

    [DllImport("user32.dll")]
    [return: MarshalAs(UnmanagedType.Bool)]
    private static extern bool AllowSetForegroundWindow(uint processId);

    [DllImport("user32.dll")]
    [return: MarshalAs(UnmanagedType.Bool)]
    private static extern bool SetForegroundWindow(nint window);
}
