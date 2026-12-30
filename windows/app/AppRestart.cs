using System.Runtime.InteropServices;

namespace BiblePlanner.App;

/// <summary>Has Windows open the app again after it closes it to install an update, which it only does for one that asks.</summary>
internal static class AppRestart
{
    // Only after an update: not after a crash, a hang or a restart of the computer.
    private const uint OnlyAfterUpdate = 1 | 2 | 8;

    /// <summary>Before the install begins. Windows ignores it in an app open for less than a minute.</summary>
    public static void Register()
    {
        var result = RegisterApplicationRestart(null, OnlyAfterUpdate);
        if (result != 0) AppLog.Write($"The app won't open again after the update: 0x{result:X8}");
    }

    [DllImport("kernel32.dll", ExactSpelling = true, CharSet = CharSet.Unicode)]
    private static extern int RegisterApplicationRestart(string? commandLine, uint flags);
}
