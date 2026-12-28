using System.Runtime.InteropServices;

namespace BiblePlanner.App;

/// <summary>Whether the app was installed from its package, whose manifest then names it to Windows.</summary>
internal static class PackageIdentity
{
    private const int NoPackage = 15700;

    public static bool IsPackaged { get; } = HasPackage();

    private static bool HasPackage()
    {
        uint length = 0;
        return GetCurrentPackageFullName(ref length, 0) != NoPackage;
    }

    [DllImport("kernel32.dll", ExactSpelling = true)]
    private static extern int GetCurrentPackageFullName(ref uint length, nint name);
}
