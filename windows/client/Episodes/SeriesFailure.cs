using BiblePlanner.Client.Localization;

namespace BiblePlanner.Client.Episodes;

/// <summary>Why the episodes, or a series, aren't on screen.</summary>
internal static class SeriesFailure
{
    /// <summary>Empty when nothing is wrong.</summary>
    public static string TextOf(EpisodesContent content, AppStrings strings) => content switch
    {
        EpisodesContent.Failed => strings.Get("episodes_failed"),
        EpisodesContent.Refused => strings.Get("episodes_app_check_failed"),
        EpisodesContent.NotPublished => strings.Get("episodes_not_published"),
        _ => "",
    };
}
