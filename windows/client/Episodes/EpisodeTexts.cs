using BiblePlanner.Client.Localization;

namespace BiblePlanner.Client.Episodes;

/// <summary>The words every screen says the same thing about an episode or a series with.</summary>
public static class EpisodeTexts
{
    public static string ContinueOf(ContinueEpisodeKind kind, int episodeNumber, AppStrings strings) => kind switch
    {
        ContinueEpisodeKind.CONTINUE when IsIntroduction(episodeNumber) => strings.Get("episode_continue_introduction"),
        ContinueEpisodeKind.CONTINUE => strings.Get("episode_continue", episodeNumber),
        ContinueEpisodeKind.START when IsIntroduction(episodeNumber) => strings.Get("episode_start_introduction"),
        ContinueEpisodeKind.START => strings.Get("episode_start", episodeNumber),
        _ => strings.Get("episode_listen_again"),
    };

    /// <summary>What titles the episode offered first.</summary>
    public static string SuggestionOf(ContinueEpisodeState episode, AppStrings strings) => episode.Reason switch
    {
        EpisodeSuggestionReason.START => strings.Get("episodes_start_here"),
        EpisodeSuggestionReason.READING_PLAN => strings.Get("episodes_for_your_reading", episode.BookName),
        EpisodeSuggestionReason.UP_NEXT => strings.Get("episodes_up_next"),
        EpisodeSuggestionReason.LISTEN_AGAIN => strings.Get("episodes_listen_again_title"),
        _ => strings.Get("episodes_continue_listening"),
    };

    /// <summary>What the episodes are, until something was heard; empty after that.</summary>
    public static string AboutOf(ContinueEpisodeState episode, AppStrings strings)
    {
        if (episode.IsTabIntroduced) return "";
        var about = strings.Get("episodes_about");
        return episode.IsFree ? $"{about} {strings.Get("episodes_about_free")}" : about;
    }

    /// <summary>Every introduction has the same title, so the series says which one it is.</summary>
    public static string SuggestionPlaceOf(ContinueEpisodeState episode, AppStrings strings) =>
        PlaceOf(episode.BookName, episode.EpisodeNumber, strings);

    /// <summary>What the button of the episode offered first does.</summary>
    public static string ActionOf(ContinueEpisodeState episode, AppStrings strings) =>
        episode is { IsFree: true, Kind: ContinueEpisodeKind.START }
            ? strings.Get("episodes_start_free", episode.Minutes)
            : ContinueOf(episode.Kind, episode.EpisodeNumber, strings);

    /// <summary>What a series nobody started has and costs, or how much of a started one was heard.</summary>
    public static string SeriesOf(SeriesCardState series, AppStrings strings)
    {
        if (series.UnstartedAccess is not { } access)
        {
            return ProgressOf(series.FinishedCount, series.EpisodeCount, series.Percent, series.IsFinished, strings);
        }
        var count = strings.GetPlural("episodes_count", series.EpisodeCount);
        return access switch
        {
            EpisodeBookAccess.FREE_INTRODUCTION => $"{count} · {strings.Get("episodes_free_introduction")}",
            EpisodeBookAccess.PRO => $"{count} · {strings.Get("episodes_pro")}",
            _ => count,
        };
    }

    public static string ProgressOf(int finishedCount, int episodeCount, int percent, bool isFinished, AppStrings strings)
    {
        var progress = strings.Get("episode_progress", finishedCount, episodeCount, percent);
        return isFinished ? $"{progress} · {strings.Get("episode_series_completed")}" : progress;
    }

    /// <summary>The series an episode is in and its number there, such as "Genesis · Ep. 2" or "Genesis · Introduction".</summary>
    public static string PlaceOf(string seriesName, int episodeNumber, AppStrings strings) => IsIntroduction(episodeNumber)
        ? strings.Get("episodes_book_introduction", seriesName)
        : strings.Get("episodes_search_episode_label", seriesName, episodeNumber);

    /// <summary>An episode's number in its series, such as "Ep. 2" or "Introduction".</summary>
    public static string NumberOf(int episodeNumber, AppStrings strings) => IsIntroduction(episodeNumber)
        ? strings.Get("episodes_part_introduction")
        : strings.Get("episodes_episode_number", episodeNumber);

    /// <summary>An episode's number in full, such as "Episode 2 of 16", without a count until the series loads.</summary>
    public static string NumberInFullOf(int episodeNumber, int? count, AppStrings strings) => (IsIntroduction(episodeNumber), count) switch
    {
        (true, _) => strings.Get("episodes_part_introduction"),
        (_, { } all) => strings.Get("episode_player_episode_of", episodeNumber, all),
        _ => strings.Get("episode_player_episode", episodeNumber),
    };

    /// <summary>What the button that removes a downloaded episode does.</summary>
    public static string RemovalOf(string seriesName, int episodeNumber, AppStrings strings) => IsIntroduction(episodeNumber)
        ? strings.Get("episodes_downloads_remove_introduction", seriesName)
        : strings.Get("episodes_downloads_remove_item", seriesName, episodeNumber);

    /// <summary>What the question before removing a downloaded episode says.</summary>
    public static string RemovalMessageOf(int episodeNumber, AppStrings strings) => IsIntroduction(episodeNumber)
        ? strings.Get("episodes_download_remove_introduction_message")
        : strings.Get("episodes_download_remove_message", episodeNumber);

    // A series counts from its introduction, which people know by its name rather than by a number.
    private static bool IsIntroduction(int episodeNumber) => episodeNumber == 0;

    /// <summary>What the button of an episode's download does now.</summary>
    public static string DownloadOf(EpisodeDownload download, int percent, string seriesName, int episodeNumber, AppStrings strings) =>
        download switch
        {
            EpisodeDownload.Downloading => strings.Get("episodes_download_cancel", percent),
            EpisodeDownload.Downloaded => RemovalOf(seriesName, episodeNumber, strings),
            _ => strings.Get("episodes_download"),
        };

    /// <summary>What an episode is about, how long it is and how it stands.</summary>
    public static string DetailsOf(EpisodeState episode, AppStrings strings)
    {
        var chapters = (episode.FirstChapter, episode.LastChapter) switch
        {
            ({ } first, { } last) when first == last => strings.Get("episodes_chapter", first),
            ({ } first, { } last) => strings.Get("episodes_chapters_range", first, last),
            _ => null,
        };
        string?[] details =
        [
            chapters,
            strings.Get("episodes_duration_minutes", episode.Minutes),
            episode.IsLocked ? strings.Get("episodes_state_pro") : null,
            episode.IsFinished ? strings.Get("episodes_state_listened") : null,
            episode.Playback switch
            {
                EpisodePlayback.PLAYING => strings.Get("episodes_state_playing"),
                EpisodePlayback.PAUSED => strings.Get("episodes_state_paused"),
                _ => null,
            },
            episode.Download == EpisodeDownload.Downloaded ? strings.Get("episodes_download_downloaded") : null,
        ];
        return string.Join(" · ", details.OfType<string>());
    }
}
