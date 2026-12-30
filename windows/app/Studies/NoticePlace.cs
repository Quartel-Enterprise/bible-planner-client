using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Media;
using Windows.Foundation;

namespace BiblePlanner.App.Studies;

/// <summary>
/// Stands a notice over the corner where the page in view ends, instead of on a row of its own. What scrolls there gets the
/// room to go past it, and what the page keeps under that, like the chat's box, stays out from under it.
/// </summary>
internal sealed class NoticePlace
{
    // Less than this is the rounding of a display's scale, and following it would never end.
    private const double Slack = 0.5;

    private static readonly DependencyProperty RoomProperty =
        DependencyProperty.RegisterAttached("Room", typeof(double), typeof(NoticePlace), new PropertyMetadata(0d));

    private readonly Grid _area;
    private readonly FrameworkElement _notice;
    private readonly Func<FrameworkElement?> _pageInView;
    private readonly Func<double> _covered;
    private readonly Func<bool> _isWanted;
    private (ScrollViewer Text, FrameworkElement Content, Thickness Margin)? _roomed;
    private double _toldHeight;

    /// <param name="area">What the pages fill, with the notice over them.</param>
    /// <param name="notice">At the bottom right of the area.</param>
    /// <param name="pageInView">Null for one the notice would hide something of.</param>
    /// <param name="covered">How much of the page's end something of its own already stands over.</param>
    /// <param name="isWanted">Whether there is something to say.</param>
    public NoticePlace(
        Grid area,
        FrameworkElement notice,
        Func<FrameworkElement?> pageInView,
        Func<double> covered,
        Func<bool> isWanted)
    {
        (_area, _notice, _pageInView, _covered, _isWanted) = (area, notice, pageInView, covered, isWanted);
        // Whatever moves the end of a page: another page, the window's size, a panel that opens, the player's bar.
        area.LayoutUpdated += (_, _) => Refresh();
    }

    /// <summary>The notice came, went, or stands somewhere else.</summary>
    public event Action? HeightChanged;

    /// <summary>
    /// There is something else to say, or nothing anymore. A notice that is out of sight takes no layout, so what comes into it
    /// moves nothing that would bring it back.
    /// </summary>
    public void Refresh()
    {
        Follow();
        if (Math.Abs(Height - _toldHeight) <= Slack) return;
        _toldHeight = Height;
        HeightChanged?.Invoke();
    }

    /// <summary>How much of the area's end is under the notice; none without it.</summary>
    public double Height => _notice.Visibility == Visibility.Visible ? _notice.Margin.Bottom + _notice.ActualHeight : 0;

    /// <summary>How much of the end of a text is under a notice, for who reads it a page at a time.</summary>
    public static double RoomIn(ScrollViewer text) => (double)text.GetValue(RoomProperty);

    private void Follow()
    {
        var page = _isWanted() ? _pageInView() : null;
        _notice.Visibility = Visible.With(page);
        if (page is null)
        {
            GiveRoom(null);
            return;
        }
        var text = FindText(page);
        var end = text is null
            ? new Rect(0, 0, _area.ActualWidth, _area.ActualHeight)
            : text.TransformToVisual(_area).TransformBounds(new Rect(0, 0, text.ActualWidth, text.ActualHeight));
        var margin = new Thickness(0, 0, Math.Max(0, _area.ActualWidth - end.Right), Math.Max(0, _area.ActualHeight - end.Bottom) + _covered());
        if (!IsSame(margin, _notice.Margin)) _notice.Margin = margin;
        if (Math.Abs(_notice.MaxWidth - end.Width) > Slack) _notice.MaxWidth = end.Width;
        GiveRoom(text);
    }

    private void GiveRoom(ScrollViewer? text)
    {
        var content = text?.Content as FrameworkElement;
        if (_roomed is { } last && last.Content != content)
        {
            last.Content.Margin = last.Margin;
            last.Text.ClearValue(RoomProperty);
            _roomed = null;
        }
        if (text is null || content is null) return;
        _roomed ??= (text, content, content.Margin);
        var own = _roomed.Value.Margin;
        var margin = new Thickness(own.Left, own.Top, own.Right, own.Bottom + _notice.ActualHeight);
        if (IsSame(margin, content.Margin)) return;
        content.Margin = margin;
        text.SetValue(RoomProperty, _notice.ActualHeight);
    }

    // The largest there is: a page may have a list beside its text.
    private static ScrollViewer? FindText(DependencyObject parent)
    {
        ScrollViewer? largest = null;
        for (var i = 0; i < VisualTreeHelper.GetChildrenCount(parent); i++)
        {
            var child = VisualTreeHelper.GetChild(parent, i);
            // A box to write in scrolls too.
            if (child is TextBox or UIElement { Visibility: Visibility.Collapsed }) continue;
            var found = child as ScrollViewer ?? FindText(child);
            if (found is not null && AreaOf(found) > (largest is null ? 0 : AreaOf(largest))) largest = found;
        }
        return largest;
    }

    private static double AreaOf(ScrollViewer text) => text.ActualWidth * text.ActualHeight;

    private static bool IsSame(Thickness one, Thickness other) =>
        Math.Abs(one.Right - other.Right) <= Slack && Math.Abs(one.Bottom - other.Bottom) <= Slack;
}
