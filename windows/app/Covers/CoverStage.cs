using BiblePlanner.Client.Bridge;
using Microsoft.UI.Xaml;
using Windows.UI.ViewManagement;

namespace BiblePlanner.App.Covers;

/// <summary>What the covers of a page share: where their files come from, and whether they may move.</summary>
public sealed class CoverStage
{
    private readonly FrameworkElement _page;
    // Kept, since it only tells of a change while it is there.
    private readonly UISettings _settings = new();

    public CoverStage(FrameworkElement page)
    {
        _page = page;
        page.RegisterPropertyChangedCallback(UIElement.VisibilityProperty, (_, _) => Changed?.Invoke());
        // Told outside the window's thread.
        _settings.AnimationsEnabledChanged += (_, _) => page.DispatcherQueue.TryEnqueue(() => Changed?.Invoke());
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

    public bool Moves => CanMove && _settings.AnimationsEnabled;

    /// <summary>A page another one covers stays open, with nobody to see its covers.</summary>
    public bool IsShown => _page.Visibility == Visibility.Visible;
}
