using BiblePlanner.Client.App;

namespace BiblePlanner.Client.Help;

/// <param name="Locale">Null while it loads.</param>
/// <param name="AccountEmail">Null when logged out.</param>
/// <param name="IsPro">Null while it loads.</param>
/// <param name="HasWhatsApp">Whether support answers on WhatsApp too, besides the email.</param>
public sealed record SupportState(string Email, string AppVersion, string? Locale, string? AccountEmail, bool? IsPro, bool HasWhatsApp)
{
    // A name, the same in every language, which the shared code puts in the message too.
    private const string Platform = "Windows";

    /// <summary>What goes in the message, each with its name.</summary>
    public IReadOnlyList<(string Name, string Value)> Details(AppTexts texts)
    {
        var strings = texts.Strings;
        return
        [
            (strings.Get("contact_support_app_version_label"), AppVersion),
            (strings.Get("contact_support_platform_label"), Platform),
            (strings.Get("contact_support_language_label"), Locale is { } locale ? texts.LanguageName(locale) : ""),
            (strings.Get(HasWhatsApp ? "contact_support_email_only_account_label" : "contact_support_account_label"), AccountEmail ?? strings.Get("contact_support_account_not_connected")),
            (strings.Get("contact_support_subscription_label"), IsPro switch
            {
                true => strings.Get("contact_support_subscription_pro"),
                false => strings.Get("contact_support_subscription_free"),
                null => "",
            }),
        ];
    }
}

/// <param name="Url">The message to write, by email or on WhatsApp.</param>
/// <param name="Text">What to copy.</param>
public sealed record SupportAction(string Type, string? Url = null, string? Text = null)
{
    public bool IsWhatsApp => Type == "whatsApp";
}

public enum WatchStatus
{
    TYPING,
    SENDING,
    CONNECTED,
    INVALID_CODE,
    TOO_MANY_ATTEMPTS,
    ACCOUNT_WITHOUT_EMAIL,
    FAILED,
    OFFLINE,
}

public sealed record WatchState(string Code, WatchStatus Status, bool CanConnect, bool IsBusy)
{
    /// <summary>The name of what to say about the code, null for nothing.</summary>
    public string? MessageName => Status switch
    {
        WatchStatus.SENDING => "connect_watch_connecting",
        WatchStatus.TYPING or WatchStatus.CONNECTED => null,
        _ => $"connect_watch_{Status.ToString().ToLowerInvariant()}",
    };
}

public sealed record WatchAction(string Type, string DeviceName);

/// <param name="QrCode">The image itself, null when it couldn't be read.</param>
public sealed record MobileAppState(string? QrCode);

public enum MobileStore
{
    PLAY_STORE,
    APP_STORE,
}

public sealed record LinkAction(string Type, string Url);

/// <summary>What the dialogs of the profile's help send the shared code.</summary>
public static class HelpEvents
{
    public static readonly object WriteToSupport = new { type = "write" };
    public static readonly object OpenSupportWhatsApp = new { type = "whatsApp" };
    public static readonly object CopySupportEmail = new { type = "copy" };
    public static readonly object ConnectWatch = new { type = "connect" };
    public static readonly object Cancel = new { type = "cancel" };

    public static object ChangeWatchCode(string text) => new { type = "changeCode", text };

    public static object OpenStore(MobileStore store) => new { type = "openStore", store };
}
