using BiblePlanner.App.Dialogs;
using BiblePlanner.Client.Episodes;
using BiblePlanner.Client.Localization;

namespace BiblePlanner.App.Episodes;

/// <summary>What a series' page and its player both ask or say.</summary>
internal static class SeriesDialogs
{
    public static QuestionDialog CreateRemoval(int episodeNumber, AppStrings strings, Func<Task> onRemove, Func<Task> onKeep) => new(
        strings.Get("episodes_download_remove_title"),
        EpisodeTexts.RemovalMessageOf(episodeNumber, strings),
        strings.Get("episodes_download_remove"),
        strings.Get("episodes_download_keep"),
        onRemove,
        onKeep);

    public static QuestionDialog CreateCelebration(string bookName, int episodeCount, AppStrings strings, Func<Task> onClose) => new(
        strings.Get("episodes_series_completed_title", bookName),
        strings.GetPlural("episodes_series_completed_message", episodeCount),
        confirm: null,
        strings.Get("episodes_series_completed_ok"),
        onClose,
        onClose);
}
