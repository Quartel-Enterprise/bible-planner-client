using System.Numerics;
using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Hosting;
using Microsoft.UI.Xaml.Media;
using Microsoft.UI.Xaml.Media.Imaging;
using Windows.Foundation;

namespace BiblePlanner.App.Profile;

/// <summary>The account's photo as the icon of its tab: round, and larger than the 16 pixels a menu gives its icons.</summary>
internal static class PhotoIcon
{
    private const double Enlargement = 1.5;

    public static IconElement Create(BitmapImage photo)
    {
        var icon = new ImageIcon
        {
            Source = photo,
            RenderTransformOrigin = new Point(0.5, 0.5),
            RenderTransform = new ScaleTransform { ScaleX = Enlargement, ScaleY = Enlargement },
        };
        // Neither the icon nor the menu's item can be round, so its visual is cut.
        var visual = ElementCompositionPreview.GetElementVisual(icon);
        var circle = visual.Compositor.CreateEllipseGeometry();
        visual.Clip = visual.Compositor.CreateGeometricClip(circle);
        icon.SizeChanged += (_, size) =>
        {
            var center = new Vector2((float)size.NewSize.Width / 2, (float)size.NewSize.Height / 2);
            circle.Center = center;
            circle.Radius = new Vector2(Math.Min(center.X, center.Y));
        };
        return icon;
    }
}
