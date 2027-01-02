using System.Runtime.InteropServices;
using BiblePlanner.App.Notifications;
using BiblePlanner.Client.App;
using BiblePlanner.Client.Reminders;
using Windows.Data.Xml.Dom;
using Windows.UI.Notifications;

namespace BiblePlanner.App.Reminders;

/// <summary>Plans the reading reminders with Windows, which shows them with the app closed too.</summary>
internal sealed class ReminderNotifications
{
    private const string Group = "reading_reminder";

    // One plan at a time and off the window's thread, since each one is some sixty calls to Windows.
    private readonly SemaphoreSlim _planning = new(1);
    // What the last plan gave Windows, kept under _planning: a change of theme, or the second state of a plan of the
    // shared code, which only adds the unread dates, has nothing new to plan.
    private IReadOnlyList<ReminderNotification>? _planned;

    // One for the window and for what is answered without it, which plan one after the other.
    private static readonly Lazy<ReminderNotifications?> LazyCurrent = new(() => Toasts.AreAvailable ? new ReminderNotifications() : null);

    // Registering the app takes a while, so it starts before anyone asks, away from the window's thread.
    private ReminderNotifications() => Task.Run(() => Toasts.Notifier);

    /// <summary>None in a run that must leave the person's own alone.</summary>
    public static ReminderNotifications? Current => LazyCurrent.Value;

    /// <summary>Whether Windows shows this app's notifications.</summary>
    public bool IsAllowed
    {
        get
        {
            // Nothing could be planned, so a reminder shown as on would never come.
            if (Toasts.Notifier is not { } notifier) return false;
            try
            {
                return notifier.Setting is not (NotificationSetting.DisabledForApplication or NotificationSetting.DisabledForUser
                    or NotificationSetting.DisabledByGroupPolicy);
            }
            catch (COMException)
            {
                // Windows doesn't know an app that never showed one ("Element not found"), which nobody could have turned off.
                return true;
            }
            catch (Exception exception)
            {
                // Asked while the app starts and on every return to it, where a failure would stop or crash it.
                AppLog.Write($"Whether notifications show wasn't known: {exception.Message}");
                return true;
            }
        }
    }

    public void Plan(RemindersState reminders, AppTexts texts) =>
        _ = PlanAsync(ReminderNotification.From(reminders, texts, Toasts.Key, DateTimeOffset.Now), reminders.UnreadDates);

    private async Task PlanAsync(IReadOnlyList<ReminderNotification> reminders, IReadOnlyList<DateOnly>? unreadDates)
    {
        await _planning.WaitAsync();
        try
        {
            await Task.Run(() =>
            {
                if (_planned is null || !_planned.SequenceEqual(reminders))
                {
                    _planned = null;
                    Replace(reminders);
                    _planned = reminders;
                }
                if (unreadDates is not null) DismissShownExcept(unreadDates);
            });
        }
        catch (Exception exception)
        {
            AppLog.Write($"The reminders weren't planned: {exception}");
        }
        finally
        {
            _planning.Release();
        }
    }

    /// <summary>Waits for a plan on its way.</summary>
    public async Task WhenPlannedAsync()
    {
        await _planning.WaitAsync();
        _planning.Release();
    }

    private void Replace(IReadOnlyList<ReminderNotification> reminders)
    {
        if (Toasts.Notifier is not { } notifier) return;
        foreach (var planned in notifier.GetScheduledToastNotifications().Where(planned => planned.Group == Group))
        {
            notifier.RemoveFromSchedule(planned);
        }
        foreach (var reminder in reminders)
        {
            try
            {
                var content = new XmlDocument();
                content.LoadXml(reminder.Content);
                notifier.AddToSchedule(new ScheduledToastNotification(content, reminder.At) { Tag = reminder.Tag, Group = Group });
            }
            catch (Exception exception)
            {
                // Its hour may just have gone by, and the other days still have theirs.
                AppLog.Write($"The reminder of {reminder.Tag} wasn't planned: {exception.Message}");
            }
        }
    }

    private static void DismissShownExcept(IReadOnlyList<DateOnly> dates)
    {
        var kept = dates.Select(ReminderNotification.TagOf).ToHashSet();
        foreach (var shown in Toasts.Shown().Where(shown => shown.Group == Group && !kept.Contains(shown.Tag))) Toasts.Remove(shown.Tag, Group);
    }
}
