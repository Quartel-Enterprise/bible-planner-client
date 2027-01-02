using BiblePlanner.Client.App;
using BiblePlanner.Client.Connection;

namespace BiblePlanner.Client.Profile;

public enum AccountStatus
{
    Loading,
    LoggedOut,
    LoggedIn,
    Error,
}

/// <summary>The name, the email and the photo are null unless someone is logged in.</summary>
/// <param name="PhotoUrl">A data address, with the photo itself, for one not uploaded yet.</param>
public sealed record AccountState(AccountStatus Status, string? Name, string? Email, string? PhotoUrl);

public sealed record OtherVersionCountState(string Abbreviation, int Count);

public sealed record AnnotationsSummaryState(
    int HighlightCount,
    int SavedCount,
    int NoteCount,
    IReadOnlyList<OtherVersionCountState> OtherVersions);

/// <summary>Each value is null while it loads.</summary>
/// <param name="CanBecomePro">Only once the account is known to have no subscription.</param>
/// <param name="IsPro">Only once the account is known to have one.</param>
/// <param name="DownloadProgress">From 0 to 1, null while no download runs.</param>
public sealed record ProfileState(
    AccountState Account,
    bool CanBecomePro,
    bool IsPro,
    bool CanDonate,
    AnnotationsSummaryState? Annotations,
    AppTheme? Theme,
    string? Locale,
    string? BibleVersion,
    double? DownloadProgress,
    DateOnly? StartDate,
    DateOnly Today,
    ReminderSummaryState? ReadingReminder,
    StudySuggestionSummary? StudySuggestion,
    bool HasInstagram,
    string AppVersion,
    bool IsCheckingForUpdate,
    ConnectionCause? ConnectionTrouble);

public sealed record ReminderSummaryState(bool IsOn, TimeOnly Time);

/// <summary>How the app suggests the study of a day that was just read.</summary>
public enum StudySuggestionSummary
{
    Dialog,
    Banner,
    Off,
}

/// <summary>A row of the profile that opens something.</summary>
public enum ProfileItem
{
    BecomePro,
    Donate,
    Annotations,
    Theme,
    Language,
    BibleVersion,
    StartDate,
    StudySuggestion,
    ReadingReminder,
    DeleteProgress,
    DeleteAccount,
    Instagram,
    Watch,
    MobileApp,
    Support,
    RateApp,
    ReleaseNotes,
    CheckForUpdate,
    Privacy,
    Terms,
    Connection,
}

public enum ProfileNotice
{
    NoProgressToDelete,
    LoginRequiresInternet,
    LogoutRequiresInternet,
    DeleteAccountRequiresInternet,
    UpToDate,
    UpdateCheckFailed,
}

/// <param name="Url">What openLink opens.</param>
/// <param name="Notice">What notify says.</param>
public sealed record ProfileAction(string Type, string? Url = null, ProfileNotice? Notice = null);

public static class ProfileEvents
{
    public static readonly object Login = new { type = "login" };
    public static readonly object Logout = new { type = "logout" };
    public static readonly object OpenAccount = new { type = "openAccount" };
    public static readonly object OpenPhoto = new { type = "openPhoto" };
    public static readonly object Edit = new { type = "edit" };
    public static readonly object OpenSubscription = new { type = "openSubscription" };

    public static object Open(ProfileItem item) => new { type = "open", item };
}
