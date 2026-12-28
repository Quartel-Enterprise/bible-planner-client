using BiblePlanner.Client.Localization;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Automation.Peers;
using Microsoft.UI.Xaml.Controls;

namespace BiblePlanner.App.Help;

/// <summary>How the last thing asked of a dialog went, which a screen reader also says. It takes no room until then.</summary>
public sealed partial class StatusMessage : UserControl
{
    private readonly AppStrings _strings;
    private readonly TextBlock _text = new() { TextWrapping = TextWrapping.Wrap };

    public StatusMessage(AppStrings strings)
    {
        _strings = strings;
        AutomationProperties.SetLiveSetting(_text, AutomationLiveSetting.Polite);
        IsTabStop = false;
        Visibility = Visibility.Collapsed;
        Content = _text;
    }

    public void Say(string name)
    {
        _text.Text = _strings.Get(name);
        Visibility = Visibility.Visible;
    }
}
