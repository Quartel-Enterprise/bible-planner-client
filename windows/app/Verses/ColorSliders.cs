using BiblePlanner.Client.Localization;
using BiblePlanner.Client.Verses;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Media;
using Windows.Foundation;
using Windows.UI;

namespace BiblePlanner.App.Verses;

/// <summary>Makes a color by its hue, its saturation and its lightness, each over the colors it goes through.</summary>
public sealed partial class ColorSliders : UserControl
{
    private const int FullTurn = 360;
    // Enough for the strips to show every color between.
    private const int HueStops = 6;
    private readonly Slider _hue = new() { Maximum = FullTurn };
    private readonly Slider _saturation = new() { Maximum = 100 };
    private readonly Slider _lightness = new() { Maximum = 100 };
    private readonly Border _hues = CreateStrip();
    private readonly Border _saturations = CreateStrip();
    private readonly Border _lightnesses = CreateStrip();
    private PickedColor _color;
    private bool _isDrawing;
    private bool _isDrawn;

    public ColorSliders()
    {
        IsTabStop = false;
        Content = new StackPanel
        {
            Spacing = 4,
            Children = { _hue, _hues, _saturation, _saturations, _lightness, _lightnesses },
        };
        foreach (var slider in new[] { _hue, _saturation, _lightness }) slider.ValueChanged += (_, _) => OnChanged();
    }

    /// <summary>What the person chose, at every point a drag goes through.</summary>
    public event Action<PickedColor>? Changed;

    public void ApplyTexts(AppStrings strings)
    {
        _hue.Header = strings.Get("windows_color_hue");
        _saturation.Header = strings.Get("windows_color_saturation");
        _lightness.Header = strings.Get("windows_color_lightness");
    }

    /// <param name="hasSaturation">False for a color whose saturation never changes.</param>
    public void Draw(PickedColor color, int lowestLightness, int highestLightness, bool hasSaturation = true)
    {
        // Already drawn, as the answer to the person's own drag and every other change of the screen are.
        var saturationVisibility = Visible.When(hasSaturation);
        if (_isDrawn && color == _color && (int)_lightness.Minimum == lowestLightness &&
            (int)_lightness.Maximum == highestLightness && _saturation.Visibility == saturationVisibility) return;
        _isDrawn = true;
        _isDrawing = true;
        // The end first: a value over it would be cut.
        _lightness.Maximum = highestLightness;
        _lightness.Minimum = lowestLightness;
        (_hue.Value, _saturation.Value, _lightness.Value) = (color.Hue, color.Saturation, color.Lightness);
        _saturation.Visibility = _saturations.Visibility = saturationVisibility;
        _isDrawing = false;
        _color = color;
        DrawStrips();
    }

    private void OnChanged()
    {
        if (_isDrawing) return;
        _color = new PickedColor((int)_hue.Value, (int)_saturation.Value, (int)_lightness.Value);
        DrawStrips();
        Changed?.Invoke(_color);
    }

    private void DrawStrips()
    {
        var hues = Enumerable.Range(0, HueStops + 1).Select(stop => _color with { Hue = stop * FullTurn / HueStops });
        _hues.Background = CreateGradient([.. hues]);
        _saturations.Background = CreateGradient([_color with { Saturation = 0 }, _color with { Saturation = 100 }]);
        _lightnesses.Background = CreateGradient(
        [
            _color with { Lightness = (int)_lightness.Minimum },
            _color with { Lightness = (int)(_lightness.Minimum + _lightness.Maximum) / 2 },
            _color with { Lightness = (int)_lightness.Maximum },
        ]);
    }

    private static Border CreateStrip() => new() { Height = 8, CornerRadius = new CornerRadius(4), Margin = new Thickness(0, -8, 0, 8) };

    private static LinearGradientBrush CreateGradient(PickedColor[] colors)
    {
        var brush = new LinearGradientBrush { StartPoint = new Point(0, 0), EndPoint = new Point(1, 0) };
        for (var i = 0; i < colors.Length; i++)
        {
            var color = colors[i].Color;
            brush.GradientStops.Add(new GradientStop
            {
                Color = Color.FromArgb(255, color.Red, color.Green, color.Blue),
                Offset = (double)i / (colors.Length - 1),
            });
        }
        return brush;
    }
}
