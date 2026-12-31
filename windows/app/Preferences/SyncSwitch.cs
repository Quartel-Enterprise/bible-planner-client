using BiblePlanner.Client.Localization;
using BiblePlanner.Client.Preferences;

namespace BiblePlanner.App.Preferences;

/// <summary>Whether a preference goes with the account to the other devices. Logged out, turning it on asks to log in.</summary>
internal sealed partial class SyncSwitch(AppStrings strings, string description, Func<object, Task> send) : DescribedSwitch(
    strings.Get("sync_across_devices_title"),
    description,
    isOn => send(PreferenceEvents.SetSync(isOn)));
