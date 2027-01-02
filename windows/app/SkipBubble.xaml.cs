using BiblePlanner.Client;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;

namespace BiblePlanner.App;

/// <summary>
/// The seconds the keys are skipping, in the place of a position bar's thumb until they stop, as a video site shows
/// them. It lies over the bar, in the same cell.
/// </summary>
public sealed partial class SkipBubble : UserControl
{
    // Windows' own, SliderHorizontalThumbWidth.
    private const double ThumbWidth = 18;
    private static readonly TimeSpan ShownTime = TimeSpan.FromMilliseconds(700);
    private readonly DispatcherTimer _hide = new() { Interval = ShownTime };
    private readonly SkipRun _run = new();
    private Slider? _bar;

    public SkipBubble()
    {
        InitializeComponent();
        _hide.Tick += (_, _) => Stop();
        SizeChanged += (_, _) => Follow();
    }

    public void Attach(Slider bar)
    {
        _bar = bar;
        bar.ValueChanged += (_, _) => Follow();
        bar.SizeChanged += (_, _) => Follow();
    }

    /// <param name="seconds">Back when negative.</param>
    public void Add(int seconds)
    {
        _run.Add(seconds);
        Seconds.Text = _run.Text;
        Opacity = 1;
        _hide.Stop();
        _hide.Start();
        Follow();
    }

    public void Stop()
    {
        _hide.Stop();
        _run.End();
        Opacity = 0;
    }

    // Not while hidden, when the timer that hides it is off: the position moves under it all the time.
    private void Follow()
    {
        if (!_hide.IsEnabled || _bar is not { } bar || bar.Maximum <= bar.Minimum) return;
        var fraction = (bar.Value - bar.Minimum) / (bar.Maximum - bar.Minimum);
        Place.X = SkipRun.LeftOf(fraction, bar.ActualWidth, ThumbWidth, ActualWidth);
    }
}
