using System.Text.Json;
using BiblePlanner.Client.App;
using BiblePlanner.Client.Bridge;

namespace BiblePlanner.Client.Placement;

/// <summary>Keeps how the window was left, in a file beside the rest of the app's data.</summary>
/// <param name="dataFolder">The one the shared code keeps its data in too.</param>
public sealed class WindowMemory(string dataFolder)
{
    private const string FileName = "window.json";
    private readonly string _file = Path.Combine(dataFolder, FileName);
    private SavedWindow? _kept;

    /// <summary>What the next run opens with, null until there is something to remember.</summary>
    public SavedWindow? Window { get; private set; }

    /// <summary>
    /// What <paramref name="appData"/>, the APPDATA variable, points to: asking Windows for the folder ignores the variable,
    /// which would take a run on made-up data to the person's own.
    /// </summary>
    public static WindowMemory? In(string? appData) =>
        string.IsNullOrEmpty(appData) ? null : new WindowMemory(Path.Combine(appData, AppFolder.Name));

    /// <summary>Reads how it was left. A file that can't be read is as none.</summary>
    public SavedWindow? Load()
    {
        try
        {
            _kept = Window = JsonSerializer.Deserialize<SavedWindow>(File.ReadAllText(_file), BridgeJson.Options);
        }
        catch (Exception exception) when (exception is IOException or UnauthorizedAccessException or JsonException)
        {
            _kept = Window = null;
        }
        return Window;
    }

    /// <summary>The window is like this now. Minimized or in full screen, it is still remembered as it was before.</summary>
    public void Observe(WindowState state, PixelRect place, double scale)
    {
        // Windows answers 0 for a window it can't tell the scale of, and JSON can't hold the endless size that would make.
        if (!double.IsFinite(scale) || scale <= 0) return;
        switch (state)
        {
            case WindowState.Restored:
                Window = new SavedWindow(place.X, place.Y, place.Width / scale, place.Height / scale, scale, IsMaximized: false);
                break;
            case WindowState.Maximized when Window is { } window:
                Window = Follow(window, place, scale) with { IsMaximized = true };
                break;
        }
    }

    /// <summary>Writes it, when it isn't what the file has.</summary>
    public void Save()
    {
        if (Window is null || Window == _kept) return;
        try
        {
            Directory.CreateDirectory(dataFolder);
            File.WriteAllText(_file, JsonSerializer.Serialize(Window, BridgeJson.Options));
            _kept = Window;
        }
        catch (Exception exception) when (exception is IOException or UnauthorizedAccessException)
        {
            // It opens as the last time it could be written.
        }
    }

    // Windows' keys take a maximized window to another screen without restoring it on the way.
    private static SavedWindow Follow(SavedWindow window, PixelRect maximized, double scale)
    {
        var (middleX, middleY) = (window.X + window.Width * window.Scale / 2, window.Y + window.Height * window.Scale / 2);
        if (maximized.Contains(middleX, middleY)) return window;
        var place = maximized.Center((int)Math.Round(window.Width * scale), (int)Math.Round(window.Height * scale));
        return window with { X = place.X, Y = place.Y, Scale = scale };
    }
}
