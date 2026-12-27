using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Input;
using Microsoft.UI.Xaml.Media;

namespace BiblePlanner.App;

/// <summary>What has the keyboard's focus inside an element.</summary>
internal static class FocusWithin
{
    /// <summary>Null when the focus is elsewhere, or the element is out of the window.</summary>
    public static Control? Find(FrameworkElement element)
    {
        if (element.XamlRoot is not { } root) return null;
        var focused = FocusManager.GetFocusedElement(root) as Control;
        for (DependencyObject? parent = focused; parent is not null; parent = VisualTreeHelper.GetParent(parent))
        {
            if (parent == element) return focused;
        }
        return null;
    }
}
