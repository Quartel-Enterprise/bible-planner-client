using System.Numerics;
using BiblePlanner.Client.Covers;
using Microsoft.UI.Composition;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Hosting;

namespace BiblePlanner.App.Covers;

/// <summary>
/// Moves a wide cover that lies over a page along with its scroll. From edge to edge it is cut from above and then folds into
/// a thumbnail in the page's bar; as a card it only goes away with the page.
/// </summary>
/// <remarks>
/// The compositor does all of it, on the same frame it scrolls the page: moved from the page's own thread, the cover would
/// come apart from the text under it.
/// </remarks>
public sealed class CoverFold
{
    private const double ThumbWidth = 64;
    private const double ThumbHeight = 36;
    private const double ThumbRounding = 9;
    // The check of a whole cover, made as small as a thumbnail wants it.
    private const double ThumbCheckScale = 0.4;
    private const string Folded = "Folded";
    private const string Translation = "Translation";
    private static readonly TimeSpan Length = TimeSpan.FromMilliseconds(240);

    // Where it is and how large, part of the way (sizes.Folded) from the page's top to its place in the bar.
    private const string Width = $"Lerp(sizes.Width, {nameof(ThumbWidth)}, sizes.Folded)";
    private const string Height =
        $"Lerp(Max(sizes.Bar, sizes.Full + scroll.Translation.Y), {nameof(ThumbHeight)}, sizes.Folded)";
    private const string Left = "sizes.Folded * sizes.ThumbLeft";
    private const string Top = $"sizes.Folded * (sizes.Bar - {nameof(ThumbHeight)}) / 2";
    private const string Scale = $"({Width} / sizes.Width)";
    // Of the whole drawing, from its bottom and before it is made smaller.
    private const string Shown = $"Min(sizes.Full, {Height} / {Scale})";

    private readonly Compositor _compositor;
    private readonly CompositionPropertySet _sizes;
    private readonly CompositionPropertySet _scroll;
    private readonly CoverView _cover;
    private readonly Visual _place;
    private readonly Visual _check;
    private readonly Visual _ground;
    // A RectangleClip would do, but its corners can't be animated.
    private readonly CompositionRoundedRectangleGeometry _cut;
    private bool _isEdgeToEdge;
    private bool _isCard;
    private double _range;

    /// <param name="scroller">What scrolls the page, under the cover.</param>
    /// <param name="place">What the cover is in, at the top left of the page. It is moved, made smaller and cut.</param>
    /// <param name="check">What is in its bottom right corner.</param>
    /// <param name="ground">What is behind the bar, which only shows once the cover is folded.</param>
    public CoverFold(ScrollViewer scroller, FrameworkElement place, CoverView cover, FrameworkElement check, FrameworkElement ground)
    {
        _cover = cover;
        ElementCompositionPreview.SetIsTranslationEnabled(place, true);
        _place = ElementCompositionPreview.GetElementVisual(place);
        _check = ElementCompositionPreview.GetElementVisual(check);
        _ground = ElementCompositionPreview.GetElementVisual(ground);
        _compositor = _place.Compositor;
        _scroll = ElementCompositionPreview.GetScrollViewerManipulationPropertySet(scroller);
        _sizes = _compositor.CreatePropertySet();
        foreach (var name in new[] { "Width", "Full", "Bar", "ThumbLeft", Folded }) _sizes.InsertScalar(name, 0);
        _cut = _compositor.CreateRoundedRectangleGeometry();
        _ground.StartAnimation(nameof(Visual.Opacity), Following("sizes.Folded"));
        check.SizeChanged += (_, args) => _check.CenterPoint = new Vector3((float)args.NewSize.Width, (float)args.NewSize.Height, 0);
    }

    /// <summary>Whether it is a thumbnail, or on its way to be one.</summary>
    public bool IsFolded { get; private set; }

    /// <summary>From edge to edge at the top of a page this wide.</summary>
    /// <param name="barHeight">How tall the bar is that it folds into.</param>
    /// <param name="thumbLeft">Where the thumbnail goes in the bar, after the button that is there.</param>
    public void Spread(double width, double barHeight, double thumbLeft)
    {
        var full = CoverHeader.FullHeight(width);
        _range = full - barHeight;
        _sizes.InsertScalar("Width", (float)width);
        _sizes.InsertScalar("Full", (float)full);
        _sizes.InsertScalar("Bar", (float)barHeight);
        _sizes.InsertScalar("ThumbLeft", (float)thumbLeft);
        if (_isEdgeToEdge) return;
        (_isEdgeToEdge, _isCard) = (true, false);
        _place.StartAnimation(nameof(Visual.Scale), Following($"Vector3({Scale}, {Scale}, 1)"));
        _place.StartAnimation(Translation, Following($"Vector3({Left}, {Top} + {Height} - sizes.Full * {Scale}, 0)"));
        _cut.StartAnimation(nameof(_cut.Offset), Following($"Vector2(0, sizes.Full - {Shown})"));
        _cut.StartAnimation(nameof(_cut.Size), Following($"Vector2(sizes.Width, {Shown})"));
        var rounding = $"sizes.Folded * {nameof(ThumbRounding)} / {Scale}";
        _cut.StartAnimation(nameof(_cut.CornerRadius), Following($"Vector2({rounding}, {rounding})"));
        _place.Clip = _compositor.CreateGeometricClip(_cut);
        var checkScale = $"Lerp(1, {nameof(ThumbCheckScale)}, sizes.Folded) / {Scale}";
        _check.StartAnimation(nameof(Visual.Scale), Following($"Vector3({checkScale}, {checkScale}, 1)"));
        _cover.FollowShown(Following(Shown));
    }

    /// <summary>As a card, where the page puts it.</summary>
    public void Ride()
    {
        // Already following the page: the page calls this on every change of its size.
        if (_isCard) return;
        _isCard = true;
        if (_isEdgeToEdge)
        {
            _isEdgeToEdge = false;
            foreach (var visual in new[] { _place, _check })
            {
                visual.StopAnimation(nameof(Visual.Scale));
                visual.Scale = Vector3.One;
            }
            _place.Clip = null;
            _cover.FollowShown(null);
            Fold(false, isAnimated: false);
        }
        _place.StartAnimation(Translation, Following("Vector3(0, scroll.Translation.Y, 0)"));
    }

    /// <summary>Folds or unfolds it where the page is scrolled to.</summary>
    public void Follow(double offset, bool isAnimated)
    {
        var isFolded = _isEdgeToEdge && CoverHeader.IsFolded(IsFolded, offset, _range);
        if (isFolded != IsFolded) Fold(isFolded, isAnimated);
    }

    private void Fold(bool isFolded, bool isAnimated)
    {
        IsFolded = isFolded;
        var to = isFolded ? 1 : 0;
        if (!isAnimated)
        {
            _sizes.StopAnimation(Folded);
            _sizes.InsertScalar(Folded, to);
            return;
        }
        // From wherever it is, when it turns back midway.
        var fold = _compositor.CreateScalarKeyFrameAnimation();
        fold.InsertKeyFrame(1, to, _compositor.CreateCubicBezierEasingFunction(new Vector2(0.42f, 0), new Vector2(0.58f, 1)));
        fold.Duration = Length;
        _sizes.StartAnimation(Folded, fold);
    }

    private ExpressionAnimation Following(string expression)
    {
        var animation = _compositor.CreateExpressionAnimation(expression);
        animation.SetReferenceParameter("sizes", _sizes);
        animation.SetReferenceParameter("scroll", _scroll);
        animation.SetScalarParameter(nameof(ThumbWidth), (float)ThumbWidth);
        animation.SetScalarParameter(nameof(ThumbHeight), (float)ThumbHeight);
        animation.SetScalarParameter(nameof(ThumbRounding), (float)ThumbRounding);
        animation.SetScalarParameter(nameof(ThumbCheckScale), (float)ThumbCheckScale);
        return animation;
    }
}
