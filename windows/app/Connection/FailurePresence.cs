using BiblePlanner.Client.Connection;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Media;

namespace BiblePlanner.App.Connection;

/// <summary>
/// What follows a failure an element tells, only while the person can see it: the notice stays away, the app tries again
/// once what failed works, and when they come back from where they fixed it. Windows tells no element that it was hidden,
/// so it asks again after each layout of the window, which hiding anything takes, and when the process changes.
/// </summary>
internal sealed class FailurePresence
{
    private readonly FrameworkElement _element;
    private readonly Action _onFixed;
    private ConnectionCause? _cause;
    private bool _isCostly;
    private bool _retries;
    private bool _isRetriedOnReturn;
    private ConnectionCenter? _center;
    private IDisposable? _shown;
    private IDisposable? _watch;
    private (ConnectionCause, bool) _watched;
    private bool _isListening;

    public FailurePresence(FrameworkElement element, Action onFixed)
    {
        (_element, _onFixed) = (element, onFixed);
        element.Loaded += (_, _) =>
        {
            if (!_isListening)
            {
                Connections.ViewsMoved += Check;
                element.LayoutUpdated += OnLayoutUpdated;
                Connections.Returned += OnReturned;
                _isListening = true;
            }
            Check();
        };
        element.Unloaded += (_, _) =>
        {
            if (element.IsLoaded) return;
            Connections.ViewsMoved -= Check;
            element.LayoutUpdated -= OnLayoutUpdated;
            Connections.Returned -= OnReturned;
            _isListening = false;
            Release();
        };
    }

    /// <param name="cause">Null while there is no failure.</param>
    /// <param name="retries">False where trying again alone would start a download nobody asked for.</param>
    /// <param name="isRetriedOnReturn">Whether coming back to the window is worth another try.</param>
    public void Set(ConnectionCause? cause, bool isCostly, bool retries, bool isRetriedOnReturn)
    {
        (_cause, _isCostly, _retries, _isRetriedOnReturn) = (cause, isCostly, retries, isRetriedOnReturn);
        // What was just drawn has its place in the window only after this turn.
        _element.DispatcherQueue.TryEnqueue(Check);
    }

    private void OnLayoutUpdated(object? sender, object e)
    {
        // Most layouts find nothing to tell, nor to let go.
        if (_cause is not null || _shown is not null) Check();
    }

    private void OnReturned()
    {
        if (_watch is not null && _isRetriedOnReturn) _onFixed();
    }

    private void Check()
    {
        var center = Connections.Center;
        if (center != _center) Release();
        _center = center;
        if (center is null || _cause is not { } cause || !IsInView())
        {
            Release();
            return;
        }
        _shown ??= center.ShowFailure();
        if (_watch is not null && (!_retries || _watched != (cause, _isCostly)))
        {
            _watch.Dispose();
            _watch = null;
        }
        if (_watch is null && _retries)
        {
            _watched = (cause, _isCostly);
            _watch = center.Watch(cause, _isCostly, _onFixed);
        }
    }

    private void Release()
    {
        _watch?.Dispose();
        _shown?.Dispose();
        (_watch, _shown) = (null, null);
    }

    private bool IsInView()
    {
        if (!_element.IsLoaded) return false;
        for (DependencyObject? node = _element; node is not null; node = VisualTreeHelper.GetParent(node))
        {
            if (node is UIElement { Visibility: Visibility.Collapsed }) return false;
        }
        return true;
    }
}
