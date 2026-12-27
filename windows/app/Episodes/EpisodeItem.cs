using Microsoft.UI.Xaml.Media;
using Microsoft.UI.Xaml.Media.Imaging;

namespace BiblePlanner.App.Episodes;

/// <summary>What the templates of the episodes turn their models into.</summary>
public static class EpisodeItem
{
    // Twice the largest one on screen, for a display with that scale.
    private const int DecodedWidth = 400;

    /// <summary>Null for no picture, which leaves the icon under it in view, as one that doesn't load does.</summary>
    public static ImageSource? Picture(string? address) =>
        Uri.TryCreate(address, UriKind.Absolute, out var url) && url.Scheme == Uri.UriSchemeHttps
            ? new BitmapImage(url) { DecodePixelWidth = DecodedWidth }
            : null;

    public static string StateGlyph(bool isPlaying, bool isLocked) =>
        isPlaying ? "\uE767" : isLocked ? "\uE72E" : "\uE768";

    public static string DownloadGlyph(bool isDownloading, bool isDownloaded) =>
        isDownloading ? "\uE711" : isDownloaded ? "\uE74D" : "\uE896";

    public static double DimWhen(bool isComingSoon) => isComingSoon ? 0.5 : 1;
}
