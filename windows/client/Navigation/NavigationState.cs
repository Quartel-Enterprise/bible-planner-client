namespace BiblePlanner.Client.Navigation;

/// <summary>The back stack of the shared code, from the bottom to what is on top.</summary>
public sealed record NavigationState(IReadOnlyList<RouteState> Routes);

public sealed record RouteState(int Id, RouteKind Kind);

public enum RouteKind
{
    Main,
    Day,
    BookDetails,
    Reader,
    BibleVersions,
    Annotations,
    ShareVerseImage,
    ReaderAppearance,
    VerseSelection,
    VerseNote,
    ShareVerse,
    DeleteVersion,
    PendingBibleUpdates,
    DeleteNotes,
    EditPlanStartDate,
    DeleteAllProgress,
    AddNotesFreeWarning,
    Theme,
    Language,
    Login,
    LoginWarning,
    LoginNudge,
    Logout,
    AccountDetails,
    RenameDevice,
    DeleteAccount,
    EditProfile,
    EditName,
    PhotoSource,
    CropPhoto,
    DayStudy,
    ChapterStudy,
    ProLimit,
    Chat,
    Completion,
    StudySuggestion,
    Player,
    ReleaseNotes,
    Legal,
    Support,
    Watch,
    MobileApp,
    ReadingReminder,
    Series,
    Paywall,
    Congrats,
    Subscription,
    Donation,
    PixQr,
    DeleteColor,
    EpisodePlayer,
    ExpandedPhoto,
}

public static class NavigationEvents
{
    public static object Close(int route) => new { type = "close", route };
}
