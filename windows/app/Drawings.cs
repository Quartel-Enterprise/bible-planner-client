using Microsoft.UI.Xaml.Markup;
using Microsoft.UI.Xaml.Media;

namespace BiblePlanner.App;

/// <summary>An icon that Windows' own font doesn't have.</summary>
public enum Drawing
{
    None,
    Sparkle,
    Watch,
    WhatsApp,
}

/// <summary>
/// The icons Android takes from Material Icons (see docs/third-party-notices.md), on a square of 24. The watch is the outlined one, to go
/// with the lines of the font's icons beside it. WhatsApp's is its own mark.
/// </summary>
public static class Drawings
{
    private const string SparkleData =
        "M19.46,8l0.79,-1.75L22,5.46c0.39,-0.18 0.39,-0.73 0,-0.91l-1.75,-0.79L19.46,2c-0.18,-0.39 -0.73,-0.39 -0.91,0l-0.79,1.75L16,4.54c-0.39,0.18 -0.39,0.73 0,0.91l1.75,0.79L18.54,8C18.72,8.39 19.28,8.39 19.46,8zM11.5,9.5L9.91,6C9.56,5.22 8.44,5.22 8.09,6L6.5,9.5L3,11.09c-0.78,0.36 -0.78,1.47 0,1.82l3.5,1.59L8.09,18c0.36,0.78 1.47,0.78 1.82,0l1.59,-3.5l3.5,-1.59c0.78,-0.36 0.78,-1.47 0,-1.82L11.5,9.5zM18.54,16l-0.79,1.75L16,18.54c-0.39,0.18 -0.39,0.73 0,0.91l1.75,0.79L18.54,22c0.18,0.39 0.73,0.39 0.91,0l0.79,-1.75L22,19.46c0.39,-0.18 0.39,-0.73 0,-0.91l-1.75,-0.79L19.46,16C19.28,15.61 18.72,15.61 18.54,16z";

    private const string WatchData =
        "M14.31,2l0.41,2.48C13.87,4.17 12.96,4 12,4c-0.95,0 -1.87,0.17 -2.71,0.47L9.7,2h4.61m0.41,17.52L14.31,22L9.7,22l-0.41,-2.47c0.84,0.3 1.76,0.47 2.71,0.47c0.96,0 1.87,-0.17 2.72,-0.48M16,0L8,0l-0.95,5.73C5.19,7.19 4,9.45 4,12s1.19,4.81 3.05,6.27L8,24h8l0.96,-5.73C18.81,16.81 20,14.54 20,12s-1.19,-4.81 -3.04,-6.27L16,0zM12,18c-3.31,0 -6,-2.69 -6,-6s2.69,-6 6,-6s6,2.69 6,6s-2.69,6 -6,6z";

    private const string WhatsAppData =
        "M12.04 2C6.58 2 2.13 6.45 2.13 11.91C2.13 13.66 2.59 15.36 3.45 16.86L2.05 22L7.3 20.62C8.75 21.41 10.38 21.83 12.04 21.83C17.5 21.83 21.95 17.38 21.95 11.92C21.95 9.27 20.92 6.78 19.05 4.91C17.18 3.03 14.69 2 12.04 2M12.05 3.67C14.25 3.67 16.31 4.53 17.87 6.09C19.42 7.65 20.28 9.72 20.28 11.92C20.28 16.46 16.58 20.15 12.04 20.15C10.56 20.15 9.11 19.76 7.85 19L7.55 18.83L4.43 19.65L5.26 16.61L5.06 16.29C4.24 15 3.8 13.47 3.8 11.91C3.81 7.37 7.5 3.67 12.05 3.67M8.53 7.33C8.37 7.33 8.1 7.39 7.87 7.64C7.65 7.89 7 8.5 7 9.71C7 10.93 7.89 12.1 8 12.27C8.14 12.44 9.76 14.94 12.25 16C12.84 16.27 13.3 16.42 13.66 16.53C14.25 16.72 14.79 16.69 15.22 16.63C15.7 16.56 16.68 16.03 16.89 15.45C17.1 14.87 17.1 14.38 17.04 14.27C16.97 14.17 16.81 14.11 16.56 14C16.31 13.86 15.09 13.26 14.87 13.18C14.64 13.1 14.5 13.06 14.31 13.3C14.15 13.55 13.67 14.11 13.53 14.27C13.38 14.44 13.24 14.46 13 14.34C12.74 14.21 11.94 13.95 11 13.11C10.26 12.45 9.77 11.64 9.62 11.39C9.5 11.15 9.61 11 9.73 10.89C9.84 10.78 10 10.6 10.1 10.45C10.23 10.31 10.27 10.2 10.35 10.04C10.43 9.87 10.39 9.73 10.33 9.61C10.27 9.5 9.77 8.26 9.56 7.77C9.36 7.29 9.16 7.35 9 7.34C8.86 7.34 8.7 7.33 8.53 7.33Z";

    /// <summary>A new one each time, since two elements can't share a geometry.</summary>
    public static Geometry? Of(Drawing drawing) => drawing switch
    {
        Drawing.Sparkle => GeometryOf(SparkleData),
        Drawing.Watch => GeometryOf(WatchData),
        Drawing.WhatsApp => GeometryOf(WhatsAppData),
        _ => null,
    };

    internal static Geometry GeometryOf(string data) => (Geometry)XamlBindingHelper.ConvertValue(typeof(Geometry), data);
}
