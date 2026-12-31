using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Controls;

namespace BiblePlanner.App.Preferences;

/// <summary>A switch with a line that says what it does, which shows only what the shared state says.</summary>
internal partial class DescribedSwitch : StackPanel
{
    private readonly ToggleSwitch _switch;
    private bool _isOn;

    public DescribedSwitch(string title, string description, Func<bool, Task> turn)
    {
        _switch = new ToggleSwitch { Header = title, OnContent = "", OffContent = "" };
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
            await turn(wanted);
        };
    }

    public void Update(bool isOn)
    {
        _isOn = isOn;
        _switch.IsOn = isOn;
    }
}
