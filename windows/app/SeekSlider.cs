using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Controls.Primitives;
using Microsoft.UI.Xaml.Input;

namespace BiblePlanner.App;

/// <summary>
/// The place in what plays: follows it, except from under the hand of whoever is moving it. Dragging tells every point
/// it goes through, and only where it stops is worth playing from.
/// </summary>
public sealed class SeekSlider
{
    private static readonly TimeSpan SeekDelay = TimeSpan.FromMilliseconds(200);
    private readonly DispatcherTimer _seek = new() { Interval = SeekDelay };
    private readonly Slider _slider;
    private readonly Func<double, Task> _onSeek;
    private bool _isDrawing;
    // While the slider is held, a pause in the drag is not where it stops.
    private bool _isHeld;
    private bool _isSeekPending;

    public SeekSlider(Slider slider, Func<double, Task> onSeek)
    {
        (_slider, _onSeek) = (slider, onSeek);
        slider.ValueChanged += OnChanged;
        // The slider handles the pointer itself, so these listen to what it handled too.
        slider.AddHandler(UIElement.PointerPressedEvent, new PointerEventHandler((_, _) => _isHeld = true), true);
        slider.AddHandler(UIElement.PointerReleasedEvent, new PointerEventHandler(OnReleased), true);
        slider.AddHandler(UIElement.PointerCaptureLostEvent, new PointerEventHandler(OnReleased), true);
        _seek.Tick += OnSeek;
    }

    /// <param name="value">Where it is.</param>
    /// <param name="maximum">Where it ends, for a slider whose end changes: a lower one moves the value by itself.</param>
    public void Draw(double value, double? maximum = null)
    {
        _isDrawing = true;
        if (maximum is { } end) _slider.Maximum = end;
        if (!_seek.IsEnabled && !_isHeld && !_isSeekPending) _slider.Value = value;
        _isDrawing = false;
    }

    public void Stop() => _seek.Stop();

    private void OnChanged(object sender, RangeBaseValueChangedEventArgs e)
    {
        if (_isDrawing) return;
        _isSeekPending = true;
        _seek.Stop();
        _seek.Start();
    }

    private void OnReleased(object sender, PointerRoutedEventArgs e)
    {
        if (!_isHeld) return;
        _isHeld = false;
        if (!_isSeekPending) return;
        _seek.Stop();
        _seek.Start();
    }

    private async void OnSeek(object? sender, object e)
    {
        _seek.Stop();
        // Once it is let go, which starts the wait again.
        if (_isHeld) return;
        _isSeekPending = false;
        await _onSeek(_slider.Value);
    }
}
