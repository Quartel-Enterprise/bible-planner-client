using BiblePlanner.Client.App;
using BiblePlanner.Client.Versions;

namespace BiblePlanner.Client.Episodes;

/// <summary>A downloaded episode in the list of all of them, which free space from any series.</summary>
/// <param name="Name">The series and the number.</param>
/// <param name="Details">The language and the size.</param>
/// <param name="RemoveName">What its button does, said in full.</param>
public sealed record DownloadedEpisodeRow(DownloadedEpisodeState Episode, string Name, string Details, string RemoveName)
{
    internal static IReadOnlyList<DownloadedEpisodeRow> From(EpisodeDownloadsState downloads, AppTexts texts) =>
    [
        .. downloads.Episodes.Select(episode => new DownloadedEpisodeRow(
            episode,
            texts.Strings.Get("episodes_downloads_item", episode.BookName, episode.EpisodeNumber),
            texts.Strings.Get(
                "episodes_downloads_item_details",
                texts.LanguageName(episode.Language),
                DownloadTexts.Size(episode.Bytes, texts.Strings)),
            texts.Strings.Get("episodes_downloads_remove_item", episode.BookName, episode.EpisodeNumber))),
    ];
}
