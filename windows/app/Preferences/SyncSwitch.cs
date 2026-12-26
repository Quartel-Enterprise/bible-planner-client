using BiblePlanner.Client.Localization;
using BiblePlanner.Client.Preferences;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Controls;

namespace BiblePlanner.App.Preferences;

/// <summary>Whether a preference goes with the account to the other devices. Logged out, turning it on asks to log in.</summary>
internal sealed partial class SyncSwitch : StackPanel
{
    private readonly ToggleSwitch _switch;
    private bool _isOn;

    public SyncSwitch(AppStrings strings, string description, Func<object, Task> send)
    {
        _switch = new ToggleSwitch { Header = strings.Get("sync_across_devices_title"), OnContent = "", OffContent = "" };
        AutomationProperties.SetHelpText(_switch, description);
        Children.Add(_switch);
        Children.Add(new TextBlock
        {
            Text = description,
            Style = (Style)Application.Current.Resources["CaptionTextBlockStyle"],
            Opacity = 0.7,
            TextWrapping = TextWrapping.Wrap,
        });
        _switch.Toggled += async (_, _) =>
        {
            if (_switch.IsOn == _isOn) return;
            var wanted = _switch.IsOn;
            // The shared state decides what it shows.
            _switch.IsOn = _isOn;
            await send(PreferenceEvents.SetSync(wanted));
        };
    }

    public void Update(bool isOn)
    {
        _isOn = isOn;
        _switch.IsOn = isOn;
    }
}
