using BiblePlanner.Client.Bridge;
using BiblePlanner.Client.Reminders;

namespace BiblePlanner.App.Reminders;

/// <summary>Answers the buttons of a reminder with no window open, on a process of the shared code that runs only for it.</summary>
internal static class WindowlessAnswers
{
    public static async Task SendAsync(IReadOnlyList<ReminderLink> links)
    {
        var notifications = ReminderNotifications.CreateOrNull();
        try
        {
            var process = BridgeProcess.Start(BridgeRuntime.Find(AppContext.BaseDirectory), AppLog.PathOf("bridge.log"), WindowsProxy.Find());
            process.SkipsClassArchive = true;
            await ReminderAnswers.SendAsync(
                process,
                notifications?.IsAllowed ?? true,
                links,
                (reminders, texts) => notifications?.Plan(reminders, texts));
        }
        catch (Exception exception)
        {
            AppLog.Write($"The reminder's button wasn't answered: {exception}");
        }
        // Also after a failure: a plan cut halfway would leave days without their reminder.
        if (notifications is not null) await notifications.WhenPlannedAsync();
    }
}
