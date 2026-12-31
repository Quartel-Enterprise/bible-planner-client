using BiblePlanner.Client.Bridge;
using Microsoft.UI.Xaml;

namespace BiblePlanner.App.Covers;

/// <summary>What the covers of a page share: where their files come from, and whether they may move.</summary>
public sealed class CoverStage
{
    private readonly FrameworkElement _page;
    private readonly WindowsAnimations _animations;

    public CoverStage(FrameworkElement page)
    {
        _page = page;
        page.RegisterPropertyChangedCallback(UIElement.VisibilityProperty, (_, _) => Changed?.Invoke());
        _animations = new WindowsAnimations(page, () => Changed?.Invoke());
    }

    public event Action? Changed;

    public BridgeClient? Bridge
    {
        get;
        set
        {
            if (field == value) return;
            field = value;
            Changed?.Invoke();
        }
    }

    /// <summary>Whether the page wants them to move, which Windows' own setting for animations may still stop.</summary>
    public bool CanMove
    {
        get;
        set
        {
            if (field == value) return;
            field = value;
            Changed?.Invoke();
        }
    }

    public bool Moves => CanMove && _animations.IsOn;

    /// <summary>A page another one covers stays open, with nobody to see its covers.</summary>
    public bool IsShown => _page.Visibility == Visibility.Visible;
}
