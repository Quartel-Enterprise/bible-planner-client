namespace BiblePlanner.Client.SignIn;

public enum LoginProvider
{
    GOOGLE,
    APPLE,
}

public enum TestAccount
{
    FREE,
    PRO,
}

public enum LoginError
{
    CONNECTION,
    EMAIL_REQUIRED,
    GENERIC,
    SERVER,
    UNCONFIRMED,
    SLOW_NETWORK,
    CAPTIVE_PORTAL,
    WRONG_CLOCK,
}

/// <param name="LoadingProvider">The one whose page is open in the browser.</param>
/// <param name="TestAccounts">Empty unless the app runs from a checkout that has their secret.</param>
/// <param name="LoadingTestAccount">The one signing in.</param>
/// <param name="Error">Null unless the last try failed.</param>
public sealed record LoginState(
    IReadOnlyList<LoginProvider> Providers,
    LoginProvider? LoadingProvider,
    IReadOnlyList<TestAccount> TestAccounts,
    TestAccount? LoadingTestAccount,
    LoginError? Error,
    string PrivacyUrl,
    string TermsUrl)
{
    /// <summary>Whether any sign-in runs, a provider's or a test account's: one at a time, or two would race for the session.</summary>
    public bool IsSigningIn => LoadingProvider is not null || LoadingTestAccount is not null;
}

/// <param name="Reason">The shared code's key for what asked for an account.</param>
public sealed record LoginWarningState(string Reason)
{
    /// <summary>The text that says why, or none for a reason the shared code adds later.</summary>
    public string? TextName => Reason switch
    {
        "purchase" => "login_warning_message_purchase",
        "day_study" or "chapter_study" => "login_warning_message_day_study",
        "ai_chat" => "login_warning_message_ai_chat",
        "chapter_listening" => "login_warning_message_chapter_listening",
        "preferences_theme" => "login_warning_message_theme",
        "preferences_language" => "login_warning_message_language",
        "preferences_bible_version" => "login_warning_message_bible_version",
        "preferences_study_suggestion" => "login_warning_message_study_suggestion",
        _ => null,
    };
}

public sealed record LoginNudgeState(bool IsDontShowAgainOn);

public enum LogoutStatus
{
    Asking,
    Syncing,
    EndingSession,

    /// <summary>Asks whether to sign out without the changes that couldn't be sent.</summary>
    Unsynced,
}

public sealed record LogoutState(LogoutStatus Status);

public sealed record LogoutAction(string Type)
{
    public const string Error = "error";
    public const string SignedOut = "signedOut";
}

/// <param name="Url">The provider's page, which goes on with the sign-in in the browser.</param>
public sealed record LoginAction(string Type, string Url);

public static class LoginEvents
{
    public static readonly object Dismiss = new { type = "dismiss" };

    public static object SignIn(LoginProvider provider) => new { type = "signIn", provider };

    public static object SignInToTestAccount(TestAccount account) => new { type = "signInToTestAccount", account };
}

public static class LoginNudgeEvents
{
    public static readonly object Login = new { type = "login" };
    public static readonly object Dismiss = new { type = "dismiss" };

    public static object SetDontShowAgain(bool isOn) => new { type = "setDontShowAgain", isOn };
}

public static class LogoutEvents
{
    public static readonly object Confirm = new { type = "confirm" };
    public static readonly object ConfirmUnsynced = new { type = "confirmUnsynced" };
    public static readonly object Cancel = new { type = "cancel" };
}
