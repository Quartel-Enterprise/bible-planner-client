namespace BiblePlanner.Client.Placement;

/// <param name="WorkArea">What the taskbar leaves of it.</param>
/// <param name="Scale">How many pixels one of the app's units takes.</param>
public sealed record Screen(PixelRect WorkArea, double Scale);
