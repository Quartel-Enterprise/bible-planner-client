using BiblePlanner.Client.Localization;

namespace BiblePlanner.Client.Versions;

/// <summary>How the size and the progress of a download are written, as the other apps do.</summary>
public static class DownloadTexts
{
    private const long Megabyte = 1_000_000;

    /// <summary>In megabytes with one decimal, cut rather than rounded, like "4.3 MB".</summary>
    public static string Size(long bytes, AppStrings strings) =>
        strings.Get("megabytes_size", bytes / Megabyte, bytes % Megabyte * 10 / Megabyte);

    /// <summary>How far it is, with how much of its size when that is known; empty when it isn't in progress.</summary>
    public static string Progress(DownloadState download, long? sizeInBytes, AppStrings strings)
    {
        var name = download.Status switch
        {
            DownloadStatus.Downloading => "bible_version_downloading_progress",
            DownloadStatus.Paused => "bible_version_paused_progress",
            _ => null,
        };
        if (name is null) return "";
        var status = strings.Get(name, download.ProgressText);
        if (sizeInBytes is not { } size) return status;
        var done = Size((long)(size * download.Progress), strings);
        return strings.Get(
            "bible_version_status_with_size",
            status,
            strings.Get("bible_version_size_progress", done, Size(size, strings)));
    }

    /// <summary>What a version's row says under its name.</summary>
    public static string Status(VersionState version, AppStrings strings)
    {
        if (version.Download.Status == DownloadStatus.NotStarted)
        {
            return version.SizeInBytes is { } size ? Size(size, strings) : strings.Get("bible_version_tap_to_download");
        }
        if (version.Download.Status != DownloadStatus.Downloaded)
        {
            return Progress(version.Download, version.SizeInBytes, strings);
        }
        var status = strings.Get(
            version.HasPendingUpdate ? "bible_version_update_available" : "bible_version_downloaded");
        return version.SizeInBytes is { } bytes
            ? strings.Get("bible_version_status_with_size", status, Size(bytes, strings))
            : status;
    }
}
