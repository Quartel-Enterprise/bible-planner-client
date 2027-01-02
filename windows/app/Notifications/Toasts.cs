using BiblePlanner.Client.Reminders;
using Microsoft.Win32;
using Microsoft.Windows.AppLifecycle;
using Windows.ApplicationModel.Activation;
using Windows.UI.Notifications;

namespace BiblePlanner.App.Notifications;

/// <summary>Windows' notifications of this app, and what was pressed in the one that opened it.</summary>
internal static class Toasts
{
    // Who the notifications are from in a run with no package. The installed app has another identity, its package's.
    private const string AppId = "Quare.BiblePlanner";
    private const string AppName = "Bible Planner";
    private static readonly Lazy<ToastNotifier?> LazyNotifier = new(CreateNotifier);
    private static readonly Lazy<string> LazyKey = new(() => ReminderKey.In(Environment.GetEnvironmentVariable("APPDATA")));

    /// <summary>
    /// None in an automated run, whose notifications would come up on the person's desktop, nor in one on another data folder,
    /// which would take the place of the person's own: Windows keeps one list for the app.
    /// </summary>
    public static bool AreAvailable { get; } = MainWindow.TestArea is null && string.Equals(
        Environment.GetEnvironmentVariable("APPDATA"),
        Environment.GetFolderPath(Environment.SpecialFolder.ApplicationData),
        StringComparison.OrdinalIgnoreCase);

    /// <summary>Registers the app the first time, which takes a while. Null when Windows gives none.</summary>
    public static ToastNotifier? Notifier => LazyNotifier.Value;

    public static string Key => LazyKey.Value;

    /// <summary>What was pressed in the notification that opened the app, or null when something else did.</summary>
    public static NotificationLink? Read(AppActivationArguments launch) =>
        launch.Kind == ExtendedActivationKind.Protocol && launch.Data is IProtocolActivatedEventArgs { Uri: { } address }
            ? NotificationLink.From(address, Key)
            : null;

    // The installed app is known by its package, and any other run by its name.
    public static IReadOnlyList<ToastNotification> Shown() => PackageIdentity.IsPackaged
        ? ToastNotificationManager.History.GetHistory()
        : ToastNotificationManager.History.GetHistory(AppId);

    public static void Remove(string tag, string group)
    {
        if (PackageIdentity.IsPackaged) ToastNotificationManager.History.Remove(tag, group);
        else ToastNotificationManager.History.Remove(tag, group, AppId);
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
        ActivationRegistrationManager.RegisterForProtocolActivation(NotificationLink.Scheme, "", AppName, "");
    }
}
