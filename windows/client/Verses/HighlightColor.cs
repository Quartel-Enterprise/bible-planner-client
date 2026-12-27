namespace BiblePlanner.Client.Verses;

/// <summary>A preset, known by its key, or a custom color, with its hue from 0 to 360 and the others from 0 to 100.</summary>
public sealed record HighlightColorState(string Key, int? Hue, int? Saturation, int? Lightness);

/// <param name="Opacity">How much of the color covers the page behind a highlighted text, from 0 to 1.</param>
public readonly record struct HighlightColor(byte Red, byte Green, byte Blue, double Opacity)
{
    private const double CustomOpacity = 0.35;

    // The swatches and opacities of the other apps, so a highlight looks the same on every device.
    private static readonly Dictionary<string, HighlightColor> Presets = new()
    {
        ["teal"] = new(0x26, 0xC6, 0xDA, 0.3),
        ["green"] = new(0x66, 0xBB, 0x6A, 0.3),
        ["yellow"] = new(0xE0, 0xCC, 0x30, 0.35),
        ["pink"] = new(0xEC, 0x6F, 0xA8, 0.3),
        ["orange"] = new(0xFF, 0x9E, 0x5E, 0.32),
        ["purple"] = new(0xB3, 0x88, 0xF5, 0.32),
    };

    /// <summary>Null for a preset the shared code adds later.</summary>
    public static HighlightColor? From(HighlightColorState color) => color switch
    {
        { Hue: { } hue, Saturation: { } saturation, Lightness: { } lightness } =>
            FromHsl(hue, saturation / 100.0, lightness / 100.0),
        _ => Presets.TryGetValue(color.Key, out var preset) ? preset : null,
    };

    internal static HighlightColor FromHsl(double hue, double saturation, double lightness)
    {
        var chroma = saturation * Math.Min(lightness, 1 - lightness);
        byte Channel(double offset)
        {
            var place = (offset + hue / 30) % 12;
            var value = lightness - chroma * Math.Clamp(Math.Min(place - 3, 9 - place), -1, 1);
            return (byte)Math.Round(value * 255);
        }
        return new HighlightColor(Channel(0), Channel(8), Channel(4), CustomOpacity);
    }
}
