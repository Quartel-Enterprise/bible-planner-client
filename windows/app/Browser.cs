using BiblePlanner.Client.App;
using Windows.System;

namespace BiblePlanner.App;

/// <summary>Opens a page in the person's browser, the app's review form in the Store, or a message in their email app.</summary>
internal static class Browser
{
    /// <summary>Opens Windows' own settings of the notifications.</summary>
    public static async Task OpenNotificationSettingsAsync()
    {
        try
        {
            await Launcher.LaunchUriAsync(new Uri("ms-settings:notifications"));
        }
        catch (Exception exception)
        {
            AppLog.Write($"The settings didn't open: {exception.Message}");
        }
    }

    /// <summary>Whether an email app opened with it.</summary>
    /// <param name="url">An address with the message in it.</param>
    public static async Task<bool> WriteEmailAsync(string url)
    {
        if (!Uri.TryCreate(url, UriKind.Absolute, out var message) || message.Scheme != Uri.UriSchemeMailto) return false;
        try
        {
            return await Launcher.LaunchUriAsync(message);
        }
        catch (Exception exception)
        {
            // Without the address, which has the person's email in it.
            AppLog.Write($"No email app opened: {exception.Message}");
            return false;
        }
    }

    /// <summary>Whether something opened it.</summary>
    public static async Task<bool> OpenAsync(string? url)
    {
        if (!Uri.TryCreate(url, UriKind.Absolute, out var address) || !OpenableAddress.Allows(address))
        {
            // Or a sign-in would wait for a page that never opened with nothing in the log to say why.
            AppLog.Write($"Not an address to open: {address?.Scheme ?? "no address"}");
            return false;
        }
        try
        {
            if (await Launcher.LaunchUriAsync(address)) return true;
            AppLog.Write($"No app opened {address.Scheme}://{address.Host}");
        }
        catch (Exception exception)
        {
            AppLog.Write($"{address.Scheme}://{address.Host} didn't open: {exception}");
        }
        return false;
    }
}
