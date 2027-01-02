using BiblePlanner.Client.Downloads;

namespace BiblePlanner.Client.Reminders;

/// <summary>What pressing a notification is about, in the address Windows starts the app with.</summary>
public abstract record NotificationLink
{
    /// <summary>Only this app's: the phones' own is bibleplanner.</summary>
    public const string Scheme = "bibleplanner-windows";

    /// <summary>Whether it is answered with no window.</summary>
    public virtual bool IsWindowless => false;

    /// <param name="key">What only this app knows (<see cref="ReminderKey"/>).</param>
    /// <returns>Null for any other address, since a page can open one too.</returns>
    public static NotificationLink? From(Uri? address, string key) =>
        (NotificationLink?)ReminderLink.From(address, key) ?? DownloadLink.From(address);
}
