using System.ComponentModel;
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

    /// <summary>
    /// Tells when an element is about to be hidden with the focus in it, which would fall to the top of the window. Called
    /// before the element's InitializeComponent: once its own bindings hide it, the focus is already out of it.
    /// </summary>
    /// <param name="element">What gets hidden.</param>
    /// <param name="model">What says so.</param>
    /// <param name="property">The model's property that shows it.</param>
    /// <param name="isShown">What the property says now.</param>
    /// <param name="onLost">What to do about the focus.</param>
    public static void WatchHiding(
        FrameworkElement element, INotifyPropertyChanged model, string property, Func<bool> isShown, Action onLost) =>
        model.PropertyChanged += (_, change) =>
        {
            if (change.PropertyName == property && !isShown() && Find(element) is not null) onLost();
        };
}
