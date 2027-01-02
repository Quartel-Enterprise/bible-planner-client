using System.Runtime.InteropServices;
using Microsoft.UI;
using Microsoft.UI.Xaml;
using Windows.UI.ViewManagement;

namespace BiblePlanner.App.Covers;

/// <summary>Windows' own setting for animations, and when it changes.</summary>
/// <remarks>
/// <see cref="UISettings"/> has an event for it that never came in this kind of app, so this hears the message Windows
/// sends every window instead.
/// </remarks>
internal sealed class WindowsAnimations
{
    private const uint SettingChange = 0x001A;
    private readonly UISettings _settings = new();
    private readonly Action _onChanged;
    // Kept, since Windows calls it without a reference to it.
    private readonly WindowProcedure _hear;
    private nint _window;

    /// <param name="page">What is in the window that hears it, from when it loads.</param>
    public WindowsAnimations(FrameworkElement page, Action onChanged)
    {
        _onChanged = onChanged;
        _hear = Hear;
        IsOn = _settings.AnimationsEnabled;
        page.Loaded += (_, _) => Listen(WindowOf(page));
        page.Unloaded += (_, _) =>
        {
            // Told late when the page is already back.
            if (!page.IsLoaded) Listen(0);
        };
        // One made once the page is in the window heard no Loaded.
        if (page.IsLoaded) Listen(WindowOf(page));
    }

    private delegate nint WindowProcedure(nint window, uint message, nint first, nint second, nuint id, nuint data);

    public bool IsOn { get; private set; }

    private static nint WindowOf(FrameworkElement page) =>
        Win32Interop.GetWindowFromWindowId(page.XamlRoot.ContentIslandEnvironment.AppWindowId);

    private void Listen(nint window)
    {
        if (window == _window) return;
        if (_window != 0) RemoveWindowSubclass(_window, _hear, Id);
        _window = window;
        if (window == 0) return;
        SetWindowSubclass(window, _hear, Id, 0);
        // It may have changed meanwhile.
        Read();
    }

    // Each page's own, so one that leaves doesn't silence the others.
    private nuint Id => (nuint)Marshal.GetFunctionPointerForDelegate(_hear);

    private nint Hear(nint window, uint message, nint first, nint second, nuint id, nuint data)
    {
        if (message == SettingChange) Read();
        return DefSubclassProc(window, message, first, second);
    }

    private void Read()
    {
        if (IsOn == _settings.AnimationsEnabled) return;
        IsOn = !IsOn;
        _onChanged();
    }

    [DllImport("comctl32.dll")]
    private static extern bool SetWindowSubclass(nint window, WindowProcedure procedure, nuint id, nuint data);

    [DllImport("comctl32.dll")]
    private static extern bool RemoveWindowSubclass(nint window, WindowProcedure procedure, nuint id);

    [DllImport("comctl32.dll")]
    private static extern nint DefSubclassProc(nint window, uint message, nint first, nint second);
}
