namespace BiblePlanner.Client.Navigation;

/// <summary>What the back stack puts over the main screen: its pages, the last one in view, and a dialog on top of it.</summary>
/// <param name="Panel">What stands beside the last page instead of over it, which other entries may cover.</param>
public sealed record RouteStack(IReadOnlyList<RouteState> Pages, RouteState? Panel, RouteState? Dialog)
{
    public static readonly RouteStack Empty = new([], null, null);

    public static RouteStack From(NavigationState state)
    {
        var top = state.Routes.LastOrDefault();
        return new RouteStack(
            [.. state.Routes.Where(route => IsPage(route.Kind))],
            state.Routes.LastOrDefault(route => route.Kind == RouteKind.VerseSelection),
            top is not null && IsDialog(top.Kind) ? top : null);
    }

    private static bool IsPage(RouteKind kind) => kind
        is RouteKind.Day
        or RouteKind.BookDetails
        or RouteKind.Reader
        or RouteKind.BibleVersions
        or RouteKind.Annotations
        or RouteKind.ShareVerseImage
        or RouteKind.AccountDetails
        or RouteKind.CropPhoto
        or RouteKind.DayStudy
        or RouteKind.ChapterStudy
        or RouteKind.Chat
        or RouteKind.Player
        or RouteKind.ReleaseNotes
        or RouteKind.Legal
        or RouteKind.Series
        or RouteKind.Paywall
        or RouteKind.Subscription
        or RouteKind.EpisodePlayer;

    private static bool IsDialog(RouteKind kind) =>
        !IsPage(kind) && kind is not (RouteKind.Main or RouteKind.VerseSelection);
}
