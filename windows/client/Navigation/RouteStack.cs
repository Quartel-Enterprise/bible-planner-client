namespace BiblePlanner.Client.Navigation;

/// <summary>What the back stack puts on screen: one page, and a dialog over it when one is on top.</summary>
public sealed record RouteStack(RouteState? Page, RouteState? Dialog)
{
    public static readonly RouteStack Empty = new(null, null);

    /// <summary>Page is null on the app's main screen.</summary>
    public static RouteStack From(NavigationState state)
    {
        var page = state.Routes.LastOrDefault(route => !IsDialog(route.Kind));
        var top = state.Routes.LastOrDefault();
        return new RouteStack(
            page?.Kind == RouteKind.Main ? null : page,
            top is not null && IsDialog(top.Kind) ? top : null);
    }

    private static bool IsDialog(RouteKind kind) => kind is not (RouteKind.Main or RouteKind.Day or RouteKind.BookDetails);
}
