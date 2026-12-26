namespace BiblePlanner.Client.Navigation;

/// <summary>What the back stack puts over the main screen: its pages, the last one in view, and a dialog on top of it.</summary>
public sealed record RouteStack(IReadOnlyList<RouteState> Pages, RouteState? Dialog)
{
    public static readonly RouteStack Empty = new([], null);

    public static RouteStack From(NavigationState state)
    {
        var top = state.Routes.LastOrDefault();
        return new RouteStack(
            [.. state.Routes.Where(route => route.Kind != RouteKind.Main && !IsDialog(route.Kind))],
            top is not null && IsDialog(top.Kind) ? top : null);
    }

    private static bool IsDialog(RouteKind kind) => kind
        is RouteKind.DeleteNotes
        or RouteKind.EditPlanStartDate
        or RouteKind.DeleteAllProgress
        or RouteKind.AddNotesFreeWarning
        or RouteKind.ReaderAppearance
        or RouteKind.DeleteVersion
        or RouteKind.PendingBibleUpdates;
}
