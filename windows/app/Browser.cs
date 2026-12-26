using Windows.System;

namespace BiblePlanner.App;

/// <summary>Opens a page in the person's browser.</summary>
internal static class Browser
{
    public static async Task OpenAsync(string? url)
    {
        // Only pages: Windows would start any program registered for another kind of address.
        if (!Uri.TryCreate(url, UriKind.Absolute, out var page) || page.Scheme != Uri.UriSchemeHttps) return;
        try
        {
            if (await Launcher.LaunchUriAsync(page)) return;
            AppLog.Write($"No browser opened {page.Host}");
        }
        catch (Exception exception)
        {
            AppLog.Write($"The browser didn't open: {exception}");
        }
    }
}
