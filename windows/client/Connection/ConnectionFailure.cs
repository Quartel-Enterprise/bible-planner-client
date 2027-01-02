using BiblePlanner.Client.Localization;

namespace BiblePlanner.Client.Connection;

/// <summary>What a failure's button does.</summary>
public enum FailureButton
{
    Retry,
    Fix,
    FreeSpace,
}

/// <summary>
/// What a page shows where the connection, or a full disk, kept it from loading: the drawing, what happened, what solves it
/// and when the app tries again by itself. As on the other apps: at most one filled button, the page about the trouble or
/// the text in a version already here under it, and trying again by hand as a small link where the app does it alone.
/// </summary>
/// <param name="Cause">Null for a computer with no room left.</param>
/// <param name="Drawing">The name of the drawing's file.</param>
/// <param name="ExplainText">Empty where the page about the trouble isn't offered.</param>
/// <param name="ReadDownloadedText">Empty where no downloaded version has the text.</param>
/// <param name="AutoRetryText">Empty where nothing tries again by itself.</param>
/// <param name="RetryNowText">Empty where the filled button already tries again.</param>
/// <param name="IsCostly">An AI request, repeated only once the connection was seen to fail and come back.</param>
/// <param name="RetriesByItself">False where trying again alone would start a download nobody asked for.</param>
public sealed record ConnectionFailure(
    ConnectionCause? Cause,
    string Drawing,
    string Title,
    string Message,
    FailureButton Button,
    string ButtonText,
    string ExplainText,
    string ReadDownloadedText,
    string AutoRetryText,
    string RetryNowText,
    bool IsCostly,
    bool RetriesByItself)
{
    /// <param name="subject">What the page couldn't show, which the cause's own text then explains.</param>
    /// <param name="message">Another text for the cause, where the page has one of its own.</param>
    public static ConnectionFailure Of(
        ConnectionCause cause,
        string subject,
        AppStrings strings,
        string? message = null,
        bool isCostly = false,
        bool retriesByItself = true,
        bool canReadDownloaded = false)
    {
        var fix = ConnectionTexts.FixText(cause, strings);
        // An AI request that failed alone isn't repeated, so only a fix the person makes is promised to be heard.
        var isPromised = retriesByItself && (!isCostly || fix is not null);
        var readDownloaded = canReadDownloaded ? strings.Get("connection_read_downloaded") : "";
        return new ConnectionFailure(
            cause,
            ConnectionTexts.Drawing(cause),
            ConnectionTexts.Title(cause, strings),
            $"{subject} {message ?? ConnectionTexts.Message(cause, strings)}",
            fix is null ? FailureButton.Retry : FailureButton.Fix,
            fix ?? strings.Get("connection_retry"),
            canReadDownloaded ? "" : strings.Get("connection_understand"),
            readDownloaded,
            isPromised ? ConnectionTexts.AutoRetry(cause, strings) : "",
            fix is null ? "" : strings.Get("connection_retry_now"),
            isCostly,
            retriesByItself);
    }

    /// <summary>A chapter that didn't fit, which only the person can solve, in Windows' settings.</summary>
    public static ConnectionFailure Storage(AppStrings strings, bool canReadDownloaded) => new(
        null,
        "no_storage",
        strings.Get("windows_connection_storage_title"),
        strings.Get("connection_storage_message"),
        FailureButton.FreeSpace,
        strings.Get("connection_free_space"),
        "",
        canReadDownloaded ? strings.Get("connection_read_downloaded") : "",
        "",
        strings.Get("connection_retry_now"),
        IsCostly: false,
        RetriesByItself: false);
}
