using BiblePlanner.App.Covers;
using Microsoft.UI.Xaml;

namespace BiblePlanner.CoverCheck;

/// <summary>Makes the cells of a list, and gives out again the ones it no longer uses.</summary>
internal sealed partial class CoverFactory : IElementFactory
{
    private readonly Stack<UIElement> _unused = [];

    public UIElement GetElement(ElementFactoryGetArgs args) =>
        _unused.TryPop(out var cover) ? cover : new CoverView { Book = "RUT", ReadShare = 0.5 };

    public void RecycleElement(ElementFactoryRecycleArgs args) => _unused.Push(args.Element);
}
