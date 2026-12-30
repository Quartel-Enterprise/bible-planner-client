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
    // A drag tells every point it goes through, and a change of kind the steps to it.
    private static readonly TimeSpan SaveDelay = TimeSpan.FromMilliseconds(500);
    private readonly DispatcherTimer _saveTimer = new() { Interval = SaveDelay };
    private readonly AppWindow _window;
    // The window's own, which is out of it during the full screen.
    private readonly OverlappedPresenter _presenter;
    private readonly WindowMemory? _memory;
    private double _scale;

    /// <summary>Before the window first shows, so it never flashes somewhere else.</summary>
    /// <param name="testArea">Where an automated run stays, which neither reads nor changes what the person left.</param>
    public WindowPlace(AppWindow window, RectInt32? testArea)
    {
        _window = window;
        _presenter = (OverlappedPresenter)window.Presenter;
        _memory = testArea is null ? WindowMemory.In(Environment.GetEnvironmentVariable("APPDATA")) : null;
        var saved = _memory?.Load();
        var place = WindowPlacement.Open(saved, testArea is { } area ? [ScreenOf(area)] : Screens());
        // Twice, since going to a screen of another scale changes the size on the way.
        for (var i = 0; i < 2; i++) window.MoveAndResize(new RectInt32(place.X, place.Y, place.Width, place.Height));
        FollowScale();
        // As it goes back to, before it is maximized.
        Observe();
        window.Changed += (_, args) =>
        {
            if (args.DidPositionChange || args.DidSizeChange || args.DidPresenterChange) OnChanged();
        };
        if (saved is { IsMaximized: true }) _presenter.Maximize();
        _saveTimer.Tick += (_, _) => Save();
    }

    public void Save()
    {
        _saveTimer.Stop();
        Observe();
        _memory?.Save();
    }

    // Looked at only once it settles: on its way to the full screen, the window has that size before it says it is in it.
    private void OnChanged()
    {
        FollowScale();
        if (_memory is null) return;
        _saveTimer.Stop();
        _saveTimer.Start();
    }

    private void FollowScale()
    {
        var scale = GetDpiForWindow(Win32Interop.GetWindowFromWindowId(_window.Id)) / DefaultDpi;
        if (scale == _scale) return;
        _scale = scale;
        // AppWindow counts physical pixels, so a scaled screen needs more of them.
        _presenter.PreferredMinimumWidth = _presenter.PreferredMinimumHeight =
            (int)Math.Round(WindowPlacement.MinimumSide * scale);
    }

    private void Observe()
    {
        var (position, size) = (_window.Position, _window.Size);
        _memory?.Observe(State, new PixelRect(position.X, position.Y, size.Width, size.Height), _scale);
    }

    private WindowState State => _window.Presenter is not OverlappedPresenter presenter
        ? WindowState.FullScreen
        : presenter.State switch
        {
            OverlappedPresenterState.Maximized => WindowState.Maximized,
            OverlappedPresenterState.Minimized => WindowState.Minimized,
            _ => WindowState.Restored,
        };

    // The one Windows chose for the window comes first.
    private List<Screen> Screens()
    {
        List<Screen> screens = [ScreenOf(DisplayArea.GetFromWindowId(_window.Id, DisplayAreaFallback.Nearest))];
        // By its index: going through the list with foreach throws.
        var areas = DisplayArea.FindAll();
        for (var i = 0; i < areas.Count; i++) screens.Add(ScreenOf(areas[i]));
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
