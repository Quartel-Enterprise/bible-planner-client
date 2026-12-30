using System.Runtime.InteropServices;
using BiblePlanner.Client.Placement;
using Microsoft.UI;
using Microsoft.UI.Windowing;
using Microsoft.UI.Xaml;
using Windows.Graphics;

namespace BiblePlanner.App;

/// <summary>Opens the window where it was left, and remembers where that is.</summary>
public sealed class WindowPlace
{
    // A drag tells every point it goes through.
    private static readonly TimeSpan SaveDelay = TimeSpan.FromMilliseconds(500);
    private readonly DispatcherTimer _saveTimer = new() { Interval = SaveDelay };
    private readonly AppWindow _window;
    // The window's own, which is out of it during the full screen.
    private readonly OverlappedPresenter _presenter;
    private readonly WindowMemory? _memory;
    private double _scale;
    private bool _isFullScreen;
    private bool _opensMaximized;

    /// <summary>Before the window first shows, so it never flashes somewhere else.</summary>
    /// <param name="testArea">Where an automated run stays, which neither reads nor changes what the person left.</param>
    public WindowPlace(AppWindow window, RectInt32? testArea)
    {
        _window = window;
        _presenter = (OverlappedPresenter)window.Presenter;
        _memory = testArea is null ? WindowMemory.In(Environment.GetEnvironmentVariable("APPDATA")) : null;
        var saved = _memory?.Load();
        var place = WindowPlacement.Open(saved, testArea is { } area ? [ScreenOf(area)] : Screens());
        var rect = new RectInt32(place.X, place.Y, place.Width, place.Height);
        window.MoveAndResize(rect);
        // Going to a screen of another scale changes the size on the way.
        if (window.Size.Width != rect.Width || window.Size.Height != rect.Height) window.MoveAndResize(rect);
        // As it goes back to, before it is maximized.
        Observe();
        window.Changed += (_, args) =>
        {
            if (args.DidPositionChange || args.DidSizeChange || args.DidPresenterChange) OnChanged();
        };
        _opensMaximized = saved is { IsMaximized: true };
        _saveTimer.Tick += (_, _) => Save();
    }

    /// <summary>
    /// Maximizes a window left like that, as it first shows. Windows shows one as it maximizes it, so any sooner it would be
    /// seen empty.
    /// </summary>
    public void Present()
    {
        if (!_opensMaximized) return;
        _opensMaximized = false;
        _presenter.Maximize();
    }

    public void SetFullScreen(bool isOn)
    {
        if (isOn == _isFullScreen) return;
        // Told before it goes and only after it is back: on the way, the window has the screen's size and still says it is
        // an ordinary one.
        _isFullScreen = true;
        if (isOn) _window.SetPresenter(AppWindowPresenterKind.FullScreen);
        // A presenter of the kind alone would be a new one, without the minimum size.
        else _window.SetPresenter(_presenter);
        _isFullScreen = isOn;
        OnChanged();
    }

    public void Save()
    {
        _saveTimer.Stop();
        _memory?.Save();
    }

    private void OnChanged()
    {
        Observe();
        if (_memory is null) return;
        _saveTimer.Stop();
        _saveTimer.Start();
    }

    private void Observe()
    {
        var scale = GetDpiForWindow(Win32Interop.GetWindowFromWindowId(_window.Id)) / DefaultDpi;
        if (scale != _scale)
        {
            _scale = scale;
            // AppWindow counts physical pixels, so a scaled screen needs more of them.
            _presenter.PreferredMinimumWidth = _presenter.PreferredMinimumHeight =
                (int)Math.Round(WindowPlacement.MinimumSide * scale);
        }
        var (position, size) = (_window.Position, _window.Size);
        _memory?.Observe(State, new PixelRect(position.X, position.Y, size.Width, size.Height), scale);
    }

    private WindowState State => _isFullScreen
        ? WindowState.FullScreen
        : _presenter.State switch
        {
            OverlappedPresenterState.Maximized => WindowState.Maximized,
            OverlappedPresenterState.Minimized => WindowState.Minimized,
            _ => WindowState.Restored,
        };

    // The one Windows chose for the window comes first.
    private List<Screen> Screens()
    {
        var first = DisplayArea.GetFromWindowId(_window.Id, DisplayAreaFallback.Nearest);
        List<Screen> screens = [ScreenOf(first)];
        // By its index: going through the list with foreach throws.
        var areas = DisplayArea.FindAll();
        for (var i = 0; i < areas.Count; i++)
        {
            if (areas[i].DisplayId.Value != first.DisplayId.Value) screens.Add(ScreenOf(areas[i]));
        }
        return screens;
    }

    private static Screen ScreenOf(RectInt32 testArea) =>
        ScreenOf(DisplayArea.GetFromRect(testArea, DisplayAreaFallback.Nearest)) with { WorkArea = ToPixelRect(testArea) };

    private static Screen ScreenOf(DisplayArea area)
    {
        // The two are always the same.
        var hasFailed = GetDpiForMonitor(Win32Interop.GetMonitorFromDisplayId(area.DisplayId), EffectiveDpi, out var dpi, out _) != 0;
        return new Screen(ToPixelRect(area.WorkArea), hasFailed ? 1 : dpi / DefaultDpi);
    }

    private static PixelRect ToPixelRect(RectInt32 rect) => new(rect.X, rect.Y, rect.Width, rect.Height);

    private const double DefaultDpi = 96;
    private const int EffectiveDpi = 0;

    [DllImport("user32.dll", ExactSpelling = true)]
    private static extern uint GetDpiForWindow(nint window);

    [DllImport("shcore.dll", ExactSpelling = true)]
    private static extern int GetDpiForMonitor(nint monitor, int type, out uint horizontal, out uint vertical);
}
