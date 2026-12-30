namespace BiblePlanner.Client.Placement;

/// <summary>How the window was left.</summary>
/// <param name="X">In pixels, as the desktop counts, and so is Y.</param>
/// <param name="Width">
/// In the app's units, and so is the height: as large to the eye on a screen of another scale. They are the ones a
/// maximized window goes back to.
/// </param>
/// <param name="Scale">Of the screen it was on, which tells how much of the desktop it took.</param>
public sealed record SavedWindow(int X, int Y, double Width, double Height, double Scale, bool IsMaximized);
