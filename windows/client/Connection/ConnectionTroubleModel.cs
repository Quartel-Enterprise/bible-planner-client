using System.Globalization;
using BiblePlanner.Client.Localization;

namespace BiblePlanner.Client.Connection;

public sealed record TroubleFact(string Title, string Text);

/// <summary>What still works, what is saved and what waits while the connection fails, until everything is back.</summary>
/// <param name="timeZone">Where the time of the last try is told.</param>
public sealed class ConnectionTroubleModel(TimeZoneInfo? timeZone = null) : Observable
{
    private readonly TimeZoneInfo _timeZone = timeZone ?? TimeZoneInfo.Local;
    private ConnectionTroubleState? _state;
    private AppStrings? _strings;
    private string _title = "";
    private string _message = "";
    private string _drawing = "";
    private string _button = "";
    private string _retryText = "";
    private string _lastAttempt = "";
    private string _closeText = "";
    private bool _isResolved;
    private bool _isRetrying;
    private IReadOnlyList<TroubleFact> _facts = [];

    public string Title { get => _title; private set => Set(ref _title, value); }
    public string Message { get => _message; private set => Set(ref _message, value); }

    /// <summary>Empty once everything works again.</summary>
    public string Drawing { get => _drawing; private set => Set(ref _drawing, value); }

    /// <summary>What solves it in Windows; empty where there is nothing to open.</summary>
    public string Button { get => _button; private set => Set(ref _button, value); }

    public string RetryText { get => _retryText; private set => Set(ref _retryText, value); }

    /// <summary>Empty before the first try.</summary>
    public string LastAttempt { get => _lastAttempt; private set => Set(ref _lastAttempt, value); }

    public string CloseText { get => _closeText; private set => Set(ref _closeText, value); }
    public bool IsResolved { get => _isResolved; private set => Set(ref _isResolved, value); }
    public bool IsRetrying { get => _isRetrying; private set => Set(ref _isRetrying, value); }
    public IReadOnlyList<TroubleFact> Facts { get => _facts; private set => Set(ref _facts, value); }

    public void Update(ConnectionTroubleState state)
    {
        _state = state;
        Draw();
    }

    public void UpdateTexts(AppStrings strings)
    {
        _strings = strings;
        Draw();
    }

    private void Draw()
    {
        if (_strings is not { } strings || _state is not { } state) return;
        CloseText = strings.Get("connection_trouble_close");
        IsRetrying = state.IsRetrying;
        IsResolved = state.Cause is null;
        if (state.Cause is not { } cause)
        {
            (Title, Message) = (strings.Get("connection_trouble_resolved_title"), strings.Get("connection_trouble_resolved_message"));
            (Drawing, Button, RetryText, LastAttempt, Facts) = ("", "", "", "", []);
            return;
        }
        (Title, Message) = (ConnectionTexts.Title(cause, strings), ConnectionTexts.Message(cause, strings));
        Drawing = ConnectionTexts.Drawing(cause);
        Button = ConnectionTexts.FixText(cause, strings) ?? "";
        RetryText = strings.Get(state.IsRetrying ? "connection_retrying" : "connection_retry");
        LastAttempt = state.LastAttemptAtMillis is { } millis
            ? strings.Get("connection_trouble_last_attempt", TimeZoneInfo
                .ConvertTime(DateTimeOffset.FromUnixTimeMilliseconds(millis), _timeZone)
                .ToString("t", strings.Culture))
            : "";
        List<TroubleFact> facts =
        [
            new(strings.Get("connection_trouble_works_title"), strings.Get("connection_trouble_works")),
            new(
                strings.Get("windows_connection_trouble_saved_title"),
                strings.Get(state.IsSignedIn ? "connection_trouble_saved" : "connection_trouble_saved_signed_out")),
            new(strings.Get("connection_trouble_waits_title"), strings.Get("connection_trouble_waits")),
        ];
        if (cause == ConnectionCause.Unconfirmed)
        {
            facts.Add(new(strings.Get("connection_trouble_tips_title"), strings.Get("windows_connection_trouble_tips")));
        }
        if (!Facts.SequenceEqual(facts)) Facts = facts;
    }
}
