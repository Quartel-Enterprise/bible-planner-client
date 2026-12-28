using Microsoft.UI.Xaml.Media;
using Microsoft.UI.Xaml.Media.Imaging;

namespace BiblePlanner.App.Episodes;

/// <summary>What the templates of the episodes turn their models into.</summary>
public static class EpisodeItem
{
    // Twice the largest one on screen, for a display with that scale.
    private const int DecodedWidth = 400;

    // The pictures of the listing's captures, on disk: scripts/store-screenshots/capture-windows.ps1.
    private static readonly string? SamplePictures = Environment.GetEnvironmentVariable("BIBLE_PLANNER_SAMPLE_PICTURES");

    /// <summary>Null for no picture, which leaves the icon under it in view, as one that doesn't load does.</summary>
    public static ImageSource? Picture(string? address) => Picture(address, DecodedWidth);

    public static ImageSource? Picture(string? address, int decodedWidth) =>
        Uri.TryCreate(address, UriKind.Absolute, out var url) && IsShown(url)
            ? new BitmapImage(url) { DecodePixelWidth = decodedWidth }
            : null;

    private static bool IsShown(Uri url) =>
        url.Scheme == Uri.UriSchemeHttps || (url.IsFile && SamplePictures is { } folder && IsInFolder(url.LocalPath, folder));

    // Windows paths ignore case, and the folder may be named with a separator at its end.
    private static bool IsInFolder(string path, string folder) => string.Equals(
        Path.GetDirectoryName(path),
        Path.TrimEndingDirectorySeparator(folder),
        StringComparison.OrdinalIgnoreCase);

    public static string StateGlyph(bool isPlaying, bool isLocked) =>
        isPlaying ? "\uE767" : isLocked ? "\uE72E" : "\uE768";

    public static string DownloadGlyph(bool isDownloading, bool isDownloaded) =>
        isDownloading ? "\uE711" : isDownloaded ? "\uE74D" : "\uE896";
}
