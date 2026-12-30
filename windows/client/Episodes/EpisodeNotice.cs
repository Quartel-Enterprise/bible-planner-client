using BiblePlanner.Client.App;
using BiblePlanner.Client.Localization;

namespace BiblePlanner.Client.Episodes;

/// <summary>What the shared code tells about an episode once, over the page.</summary>
public sealed record EpisodeNotice(string Type, bool IsStorageFull = false)
{
    public const string PlaybackFailed = "playbackFailed";
    public const string DownloadFailed = "downloadFailed";

    public AppNotice ToNotice(AppStrings strings) => AppNotice.Error(strings.Get(Type switch
    {
        DownloadFailed when IsStorageFull => "episodes_download_no_storage",
        DownloadFailed => "episodes_download_failed",
        _ => "episode_playback_failed",
    }));
}
