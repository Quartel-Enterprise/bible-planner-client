namespace BiblePlanner.Client.Connection;

/// <summary>Why something that needs the connection didn't happen, as the shared code tells it.</summary>
public enum ConnectionCause
{
    Server,
    Offline,
    Unconfirmed,
    SlowNetwork,
    CaptivePortal,
    WrongClock,
}

/// <summary>The notice to show: the end of the session, which comes first, or an outage's cause. Neither shows none.</summary>
public sealed record ConnectionState(ConnectionCause? Cause, bool IsSessionLost);

/// <summary>A watch of a failure on screen says it is worth trying again.</summary>
public sealed record ConnectionAction(string Type, int Watch)
{
    public const string Fixed = "fixed";
}

public static class ConnectionEvents
{
    public static readonly object Login = new { type = "login" };
    public static readonly object Understand = new { type = "understand" };

    public static object ChangeFailureScreen(bool isShown) => new { type = "failureScreen", isShown };

    public static object OpenTrouble(ConnectionCause cause) => new { type = "openTrouble", cause };

    /// <param name="isCostly">An AI request, which is only repeated once the connection was seen to fail and come back.</param>
    public static object Watch(int watch, ConnectionCause cause, bool isCostly) => new { type = "watch", watch, cause, isCostly };

    public static object Unwatch(int watch) => new { type = "unwatch", watch };
}

/// <summary>The page about the trouble. A null cause is a trouble that ended while it was open.</summary>
public sealed record ConnectionTroubleState(ConnectionCause? Cause, bool IsSignedIn, long? LastAttemptAtMillis, bool IsRetrying);

public sealed record ConnectionTroubleAction(string Type, ConnectionCause Cause)
{
    public const string OpenFix = "openFix";
}

public static class ConnectionTroubleEvents
{
    public static readonly object Retry = new { type = "retry" };
    public static readonly object Fix = new { type = "fix" };
    public static readonly object ReturnedFromFix = new { type = "returnedFromFix" };
    public static readonly object Dismiss = new { type = "dismiss" };
}
