using BiblePlanner.Client.App;
using BiblePlanner.Client.Localization;

namespace BiblePlanner.Client.Connection;

/// <summary>What each cause says, what it opens and what draws it.</summary>
public static class ConnectionTexts
{
    public static string Title(ConnectionCause cause, AppStrings strings) => strings.Get(cause switch
    {
        ConnectionCause.Server => "connection_server_title",
        ConnectionCause.Offline => "connection_offline_title",
        ConnectionCause.Unconfirmed => "connection_unconfirmed_title",
        ConnectionCause.SlowNetwork => "connection_slow_title",
        ConnectionCause.CaptivePortal => "connection_portal_title",
        ConnectionCause.WrongClock => "windows_connection_clock_title",
        _ => throw Unknown(cause),
    });

    public static string Message(ConnectionCause cause, AppStrings strings) => strings.Get(cause switch
    {
        ConnectionCause.Server => "connection_server_message",
        ConnectionCause.Offline => "connection_offline_message",
        ConnectionCause.Unconfirmed => "connection_unconfirmed_message",
        ConnectionCause.SlowNetwork => "connection_slow_message",
        ConnectionCause.CaptivePortal => "connection_portal_message",
        ConnectionCause.WrongClock => "connection_clock_message",
        _ => throw Unknown(cause),
    });

    /// <summary>Null for what the person can't fix in Windows, whose button tries again.</summary>
    public static string? FixText(ConnectionCause cause, AppStrings strings) => cause switch
    {
        ConnectionCause.Offline => strings.Get("connection_connect"),
        ConnectionCause.CaptivePortal => strings.Get("connection_open_portal"),
        ConnectionCause.WrongClock => strings.Get("connection_open_clock"),
        _ => null,
    };

    public static Uri? FixAddress(ConnectionCause cause) => cause switch
    {
        ConnectionCause.Offline => OpenableAddress.WiFiSettings,
        ConnectionCause.CaptivePortal => OpenableAddress.NetworkSignIn,
        ConnectionCause.WrongClock => OpenableAddress.DateAndTimeSettings,
        _ => null,
    };

    /// <summary>
    /// Whether coming back to the window is worth another try: what is fixed away from the app, which nothing else tells.
    /// A lost network is heard coming back, and a window is returned to far too often to ask on each, as on the iPhone.
    /// </summary>
    public static bool IsRetriedOnReturn(ConnectionCause cause) =>
        cause is ConnectionCause.WrongClock or ConnectionCause.CaptivePortal;

    /// <summary>The name of the cause's drawing, as the files of core/connection name it.</summary>
    public static string Drawing(ConnectionCause cause) => cause switch
    {
        ConnectionCause.Server => "server",
        ConnectionCause.Offline => "offline",
        ConnectionCause.Unconfirmed => "unconfirmed",
        ConnectionCause.SlowNetwork => "slow_network",
        ConnectionCause.CaptivePortal => "captive_portal",
        ConnectionCause.WrongClock => "wrong_clock",
        _ => throw Unknown(cause),
    };

    /// <summary>When the app says it tries again by itself.</summary>
    public static string AutoRetry(ConnectionCause cause, AppStrings strings) => strings.Get(cause switch
    {
        ConnectionCause.WrongClock => "connection_auto_retry_on_return",
        ConnectionCause.Offline or ConnectionCause.CaptivePortal => "connection_auto_retry",
        ConnectionCause.Server or ConnectionCause.Unconfirmed or ConnectionCause.SlowNetwork => "connection_auto_retry_alone",
        _ => throw Unknown(cause),
    });

    // A cause added later must not pass for another one.
    private static ArgumentOutOfRangeException Unknown(ConnectionCause cause) => new(nameof(cause), cause, null);
}
