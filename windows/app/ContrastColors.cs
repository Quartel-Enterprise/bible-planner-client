using BiblePlanner.Client.App;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Media;
using Windows.UI;

namespace BiblePlanner.App;

/// <summary>
/// The app's own medium and high contrast, as on the other apps: stronger words, lines and accents than Windows gives.
/// The brushes are the app's own, in App.xaml, over the ones of the same name that Windows locks, and a change of their
/// color shows at once.
/// </summary>
/// <remarks>Windows' contrast themes have dictionaries of their own, which this leaves alone.</remarks>
internal static class ContrastColors
{
    private static readonly Dictionary<string, (Color Medium, Color High)> Light = new()
    {
        ["TextFillColorPrimaryBrush"] = (Ink(0xF0), Ink(0xFF)),
        ["TextFillColorSecondaryBrush"] = (Ink(0xC4), Ink(0xF5)),
        ["TextFillColorTertiaryBrush"] = (Ink(0xA6), Ink(0xE0)),
        ["AccentTextFillColorPrimaryBrush"] = (Rgb(0x15, 0x2F, 0x94), Rgb(0x0A, 0x1B, 0x5E)),
        ["AccentTextFillColorSecondaryBrush"] = (Rgb(0x15, 0x2F, 0x94), Rgb(0x0A, 0x1B, 0x5E)),
        ["CardStrokeColorDefaultBrush"] = (Ink(0x59), Ink(0xCC)),
        ["ControlStrokeColorDefaultBrush"] = (Ink(0x73), Ink(0xE0)),
        ["ControlStrongStrokeColorDefaultBrush"] = (Ink(0xB3), Ink(0xFF)),
        ["DividerStrokeColorDefaultBrush"] = (Ink(0x4D), Ink(0xB3)),
    };

    private static readonly Dictionary<string, (Color Medium, Color High)> Dark = new()
    {
        ["TextFillColorPrimaryBrush"] = (Paper(0xFF), Paper(0xFF)),
        ["TextFillColorSecondaryBrush"] = (Paper(0xE3), Paper(0xFA)),
        ["TextFillColorTertiaryBrush"] = (Paper(0xB8), Paper(0xEB)),
        ["AccentTextFillColorPrimaryBrush"] = (Rgb(0xE8, 0xEB, 0xFF), Rgb(0xFF, 0xFF, 0xFF)),
        ["AccentTextFillColorSecondaryBrush"] = (Rgb(0xE8, 0xEB, 0xFF), Rgb(0xFF, 0xFF, 0xFF)),
        ["CardStrokeColorDefaultBrush"] = (Paper(0x59), Paper(0xCC)),
        ["ControlStrokeColorDefaultBrush"] = (Paper(0x73), Paper(0xE0)),
        ["ControlStrongStrokeColorDefaultBrush"] = (Paper(0xB3), Paper(0xFF)),
        ["DividerStrokeColorDefaultBrush"] = (Paper(0x4D), Paper(0xB3)),
    };

    // What Windows gives each, to go back to.
    private static readonly Dictionary<SolidColorBrush, Color> Standard = [];

    // The last one of App.xaml.
    private static ResourceDictionary Brushes => Application.Current.Resources.MergedDictionaries[^1];

    public static void Apply(AppContrast contrast)
    {
        foreach (var (theme, colors) in new[] { ("Light", Light), ("Default", Dark) })
        {
            var themed = (ResourceDictionary)Brushes.ThemeDictionaries[theme];
            foreach (var (name, (medium, high)) in colors)
            {
                var brush = (SolidColorBrush)themed[name];
                Standard.TryAdd(brush, brush.Color);
                brush.Color = contrast switch
                {
                    AppContrast.Medium => medium,
                    AppContrast.High => high,
                    _ => Standard[brush],
                };
            }
        }
    }

    private static Color Ink(byte alpha) => Color.FromArgb(alpha, 0, 0, 0);

    private static Color Paper(byte alpha) => Color.FromArgb(alpha, 255, 255, 255);

    private static Color Rgb(byte red, byte green, byte blue) => Color.FromArgb(255, red, green, blue);
}
