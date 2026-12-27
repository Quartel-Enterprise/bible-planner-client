using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Controls;

namespace BiblePlanner.App;

/// <summary>Says what a control with only a picture does, aloud and under the pointer.</summary>
internal static class Labels
{
    public static void Set(Control control, string label)
    {
        AutomationProperties.SetName(control, label);
        ToolTipService.SetToolTip(control, label);
    }
}
