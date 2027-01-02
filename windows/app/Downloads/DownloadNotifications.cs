using BiblePlanner.App.Notifications;
using BiblePlanner.Client.App;
using BiblePlanner.Client.Downloads;
using Windows.Data.Xml.Dom;
using Windows.UI.Notifications;

namespace BiblePlanner.App.Downloads;

/// <summary>Tells how a download ended to who isn't looking at it.</summary>
internal static class DownloadNotifications
{
    private const string VersionGroup = "version_download";
    private const string EpisodeGroup = "episode_download";
    // Only the window's thread changes it.
    private static Task _last = Task.CompletedTask;

    /// <param name="isInView">Whether the page in front of the person already shows it.</param>
    public static void Handle(DownloadsAction action, AppTexts texts, bool isInView)
    {
        if (!Toasts.AreAvailable) return;
        var notification = isInView ? null : DownloadNotification.From(action, texts);
        _last = HandleAfterAsync(_last, action, notification);
    }

    /// <summary>Waits for the ones on their way, which would be lost with the app.</summary>
    public static Task WhenShownAsync() => _last;

    // One after the other, or a download deleted as it ends could be told of after it is gone.
    private static async Task HandleAfterAsync(Task last, DownloadsAction action, DownloadNotification? notification)
    {
        await last;
        try
        {
            // Off the window's thread, which each call to Windows would hold for a moment.
            await Task.Run(() =>
            {
                if (notification is not null) Show(notification);
                else Remove(action);
            });
        }
        catch (Exception exception)
        {
            AppLog.Write($"The download's notification failed: {exception.Message}");
        }
    }

    private static void Show(DownloadNotification notification)
    {
        var content = new XmlDocument();
        content.LoadXml(notification.Content);
        Toasts.Notifier?.Show(new ToastNotification(content)
        {
            Tag = notification.Tag,
            Group = notification.IsEpisode ? EpisodeGroup : VersionGroup,
        });
    }

    // Also of one that ended in view: what was told of an earlier try no longer holds.
    private static void Remove(DownloadsAction action)
    {
        foreach (var shown in Toasts.Shown())
        {
            var isOfAction = action.Type == DownloadsAction.DismissEpisodes
                ? shown.Group == EpisodeGroup
                : shown.Tag == action.Id && shown.Group is VersionGroup or EpisodeGroup;
            if (isOfAction) Toasts.Remove(shown.Tag, shown.Group);
        }
    }
}
