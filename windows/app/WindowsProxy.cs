using BiblePlanner.Client.Bridge;
using Microsoft.Win32;

namespace BiblePlanner.App;

/// <summary>Reads the proxy of Windows' settings, as the browsers do.</summary>
internal static class WindowsProxy
{
    private const string Settings = @"Software\Microsoft\Windows\CurrentVersion\Internet Settings";

    public static SystemProxy? Find()
    {
        try
        {
            using var settings = Registry.CurrentUser.OpenSubKey(Settings);
            return settings?.GetValue("ProxyEnable") is 1
                ? SystemProxy.Parse(settings.GetValue("ProxyServer") as string, settings.GetValue("ProxyOverride") as string)
                : null;
        }
        catch (Exception exception) when (exception is IOException or UnauthorizedAccessException or System.Security.SecurityException)
        {
            AppLog.Write($"The proxy wasn't read: {exception.Message}");
            return null;
        }
    }
}
