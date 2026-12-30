using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;
using Windows.Foundation;

namespace BiblePlanner.App;

/// <summary>Says whether two things fit on one row with every word whole, in any language and size of text.</summary>
internal static class SideBySide
{
    /// <param name="start">Without a progress bar in it, which asks for the width it had before.</param>
    /// <param name="place">Called with whether they fit each time a size changes, to put them beside or under each other.</param>
    /// <param name="taken">The width of what else is on the row.</param>
    public static void Follow(Grid row, FrameworkElement start, FrameworkElement end, Action<bool> place, double taken = 0)
    {
        void Check()
        {
            if (row.ActualWidth == 0) return;
            var unlimited = new Size(double.PositiveInfinity, double.PositiveInfinity);
            start.Measure(unlimited);
            end.Measure(unlimited);
            place(taken + start.DesiredSize.Width + row.ColumnSpacing + end.DesiredSize.Width <= row.ActualWidth);
            // They were measured with more room than they have.
            start.InvalidateMeasure();
            end.InvalidateMeasure();
        }
        foreach (var element in new[] { row, start, end }) element.SizeChanged += (_, _) => Check();
    }
}
