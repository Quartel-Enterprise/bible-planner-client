using Microsoft.UI.Xaml.Markup;
using Microsoft.UI.Xaml.Media;

namespace BiblePlanner.App;

/// <summary>An icon that Windows' own font doesn't have.</summary>
public enum Drawing
{
    None,
    Sparkle,
    Watch,
}

/// <summary>
/// The icons Android takes from Material Icons (see docs/third-party-notices.md), on a square of 24. The watch is the outlined one, to go
/// with the lines of the font's icons beside it.
/// </summary>
public static class Drawings
{
    private const string SparkleData =
        "M19.46,8l0.79,-1.75L22,5.46c0.39,-0.18 0.39,-0.73 0,-0.91l-1.75,-0.79L19.46,2c-0.18,-0.39 -0.73,-0.39 -0.91,0l-0.79,1.75L16,4.54c-0.39,0.18 -0.39,0.73 0,0.91l1.75,0.79L18.54,8C18.72,8.39 19.28,8.39 19.46,8zM11.5,9.5L9.91,6C9.56,5.22 8.44,5.22 8.09,6L6.5,9.5L3,11.09c-0.78,0.36 -0.78,1.47 0,1.82l3.5,1.59L8.09,18c0.36,0.78 1.47,0.78 1.82,0l1.59,-3.5l3.5,-1.59c0.78,-0.36 0.78,-1.47 0,-1.82L11.5,9.5zM18.54,16l-0.79,1.75L16,18.54c-0.39,0.18 -0.39,0.73 0,0.91l1.75,0.79L18.54,22c0.18,0.39 0.73,0.39 0.91,0l0.79,-1.75L22,19.46c0.39,-0.18 0.39,-0.73 0,-0.91l-1.75,-0.79L19.46,16C19.28,15.61 18.72,15.61 18.54,16z";

    private const string WatchData =
        "M14.31,2l0.41,2.48C13.87,4.17 12.96,4 12,4c-0.95,0 -1.87,0.17 -2.71,0.47L9.7,2h4.61m0.41,17.52L14.31,22L9.7,22l-0.41,-2.47c0.84,0.3 1.76,0.47 2.71,0.47c0.96,0 1.87,-0.17 2.72,-0.48M16,0L8,0l-0.95,5.73C5.19,7.19 4,9.45 4,12s1.19,4.81 3.05,6.27L8,24h8l0.96,-5.73C18.81,16.81 20,14.54 20,12s-1.19,-4.81 -3.04,-6.27L16,0zM12,18c-3.31,0 -6,-2.69 -6,-6s2.69,-6 6,-6s6,2.69 6,6s-2.69,6 -6,6z";

    /// <summary>A new one each time, since two elements can't share a geometry.</summary>
    public static Geometry? Of(Drawing drawing) => drawing switch
    {
        Drawing.Sparkle => GeometryOf(SparkleData),
        Drawing.Watch => GeometryOf(WatchData),
        _ => null,
    };

    internal static Geometry GeometryOf(string data) => (Geometry)XamlBindingHelper.ConvertValue(typeof(Geometry), data);
}
