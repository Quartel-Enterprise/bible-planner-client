using BiblePlanner.Client.Connection;
using BiblePlanner.Client.Localization;

namespace BiblePlanner.Client.Episodes;

/// <summary>Why the episodes, or a series, aren't on screen.</summary>
internal static class SeriesFailure
{
    /// <summary>What the connection kept from loading; null when it isn't what failed.</summary>
    public static ConnectionFailure? ConnectionOf(ConnectionCause? cause, AppStrings strings) => cause is { } why
        ? ConnectionFailure.Of(why, strings.Get("episodes_connection_subject"), strings)
        : null;

    /// <summary>Empty when nothing is wrong, or when the connection's own page tells it.</summary>
    public static string TextOf(EpisodesContent content, ConnectionCause? cause, AppStrings strings) => content switch
    {
        _ when cause is not null => "",
        EpisodesContent.Failed => strings.Get("episodes_failed"),
        EpisodesContent.Refused => strings.Get("episodes_app_check_failed"),
        EpisodesContent.NotPublished => strings.Get("episodes_not_published"),
        _ => "",
    };
}
