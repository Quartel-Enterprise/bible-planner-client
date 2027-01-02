using System.Runtime.InteropServices;
using BiblePlanner.Client.App;
using BiblePlanner.Client.Reminders;
using Microsoft.Win32;
using Microsoft.Windows.AppLifecycle;
using Windows.ApplicationModel.Activation;
using Windows.Data.Xml.Dom;
using Windows.UI.Notifications;

namespace BiblePlanner.App.Reminders;

/// <summary>Plans the reading reminders with Windows, which shows them with the app closed too.</summary>
internal sealed class ReminderNotifications
{
    // Who the notifications are from in a run with no package. The installed app has another identity, its package's.
    private const string AppId = "Quare.BiblePlanner";
    private const string AppName = "Bible Planner";
    private const string Group = "reading_reminder";

    // One plan at a time and off the window's thread, since each one is some sixty calls to Windows.
    private readonly SemaphoreSlim _planning = new(1);
    private readonly Lazy<ToastNotifier?> _notifier = new(CreateNotifier);
    // What the last plan gave Windows, kept under _planning: a change of theme, or the second state of a plan of the
    // shared code, which only adds the unread dates, has nothing new to plan.
    private IReadOnlyList<ReminderNotification>? _planned;

    // One for the window and for what is answered without it, which plan one after the other.
    private static readonly Lazy<ReminderNotifications?> LazyCurrent = new(() =>
        MainWindow.TestArea is null && HasOwnData ? new ReminderNotifications() : null);
    private static readonly Lazy<string> Key = new(() => ReminderKey.In(Environment.GetEnvironmentVariable("APPDATA")));

    // Registering the app takes a while, so it starts before anyone asks, away from the window's thread.
    private ReminderNotifications() => Task.Run(() => _notifier.Value);

    // Whether the data is the person's: a development run sets the variable to another folder.
    private static bool HasOwnData => string.Equals(
        Environment.GetEnvironmentVariable("APPDATA"),
        Environment.GetFolderPath(Environment.SpecialFolder.ApplicationData),
        StringComparison.OrdinalIgnoreCase);

    /// <summary>
    /// None in an automated run, whose reminders would come up on the person's desktop, nor in one on another data folder,
    /// which would take the place of the person's own: Windows keeps one list for the app.
    /// </summary>
    public static ReminderNotifications? Current => LazyCurrent.Value;

    /// <summary>What was pressed in the notification that opened the app, or null when something else did.</summary>
    public static ReminderLink? Read(AppActivationArguments launch) =>
        launch.Kind == ExtendedActivationKind.Protocol && launch.Data is IProtocolActivatedEventArgs { Uri: { } address }
            ? ReminderLink.From(address, Key.Value)
            : null;

    /// <summary>Whether Windows shows this app's notifications.</summary>
    public bool IsAllowed
    {
        get
        {
            // Nothing could be planned, so a reminder shown as on would never come.
            if (_notifier.Value is not { } notifier) return false;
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
        _ = PlanAsync(ReminderNotification.From(reminders, texts, Key.Value, DateTimeOffset.Now), reminders.UnreadDates);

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
        if (_notifier.Value is not { } notifier) return;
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
        var history = ToastNotificationManager.History;
        // The installed app is known by its package, and any other run by its name.
        var (all, remove) = PackageIdentity.IsPackaged
            ? (history.GetHistory(), (Action<string>)(tag => history.Remove(tag, Group)))
            : (history.GetHistory(AppId), tag => history.Remove(tag, Group, AppId));
        foreach (var shown in all.Where(shown => shown.Group == Group && !kept.Contains(shown.Tag))) remove(shown.Tag);
    }

    private static ToastNotifier? CreateNotifier()
    {
        try
        {
            if (PackageIdentity.IsPackaged) return ToastNotificationManager.CreateToastNotifier();
            Register();
            return ToastNotificationManager.CreateToastNotifier(AppId);
        }
        catch (Exception exception)
        {
            AppLog.Write($"There are no notifications: {exception}");
            return null;
        }
    }

    // What the installed app's package says: the app's name and icon, and that its addresses open it.
    private static void Register()
    {
        var logo = Path.Combine(AppContext.BaseDirectory, "Assets", "bible_planner_logo.png");
        using (var key = Registry.CurrentUser.CreateSubKey($@"Software\Classes\AppUserModelId\{AppId}"))
        {
            key.SetValue("DisplayName", AppName);
            key.SetValue("IconUri", logo);
        }
        ActivationRegistrationManager.RegisterForProtocolActivation(ReminderLink.Scheme, "", AppName, "");
    }
}
