using BiblePlanner.Client.Help;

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
    InAppUpdate,
    BookFinale,
    ConnectionTrouble,
}

public static class NavigationEvents
{
    public static object Close(int route) => new { type = "close", route };

    /// <summary>The tab on screen now, also the one the app starts on.</summary>
    public static object ShowTab(MainTab tab) => new { type = "showTab", tab };

    /// <summary>A press on a tab, also on the one already picked.</summary>
    public static object ClickTab(MainTab tab) => new { type = "clickTab", tab };

    /// <summary>What a person did about a report of what the AI wrote, never the text.</summary>
    public static object ReportAiContent(AiContentSource source, AiReportStep step) => new { type = "reportAiContent", source, step };
}
