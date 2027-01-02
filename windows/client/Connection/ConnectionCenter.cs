using BiblePlanner.Client.Localization;

namespace BiblePlanner.Client.Connection;

/// <summary>
/// What the whole window shares about the connection: the notice of an outage or of a lost session, the failures on screen,
/// which keep it away, and the watches that tell them when to try again.
/// </summary>
public sealed class ConnectionCenter(Func<object, Task> send) : Observable
{
    private readonly Dictionary<int, Action> _watches = [];
    private ConnectionState _state = new(null, false);
    private AppStrings? _strings;
    private int _lastWatch;
    private int _shownFailures;
    private string _noticeText = "";
    private string _noticeButton = "";

    /// <summary>Empty while there is no notice.</summary>
    public string NoticeText { get => _noticeText; private set => Set(ref _noticeText, value); }

    public string NoticeButton { get => _noticeButton; private set => Set(ref _noticeButton, value); }

    public void Update(ConnectionState state)
    {
        _state = state;
        Draw();
    }

    public void UpdateTexts(AppStrings strings)
    {
        _strings = strings;
        Draw();
    }

    /// <summary>The notice's button: to sign in again, or to what explains the outage.</summary>
    public Task ActOnNoticeAsync() => send(_state.IsSessionLost ? ConnectionEvents.Login : ConnectionEvents.Understand);

    public Task OpenTroubleAsync(ConnectionCause cause) => send(ConnectionEvents.OpenTrouble(cause));

    /// <summary>Runs <paramref name="onFixed"/> each time it is worth trying again, until disposed.</summary>
    public IDisposable Watch(ConnectionCause cause, bool isCostly, Action onFixed)
    {
        var watch = ++_lastWatch;
        _watches[watch] = onFixed;
        _ = send(ConnectionEvents.Watch(watch, cause, isCostly));
        return new Subscription(() =>
        {
            if (_watches.Remove(watch)) _ = send(ConnectionEvents.Unwatch(watch));
        });
    }

    public void Handle(ConnectionAction action)
    {
        // One stopped meanwhile has nothing to try.
        if (action.Type == ConnectionAction.Fixed && _watches.TryGetValue(action.Watch, out var onFixed)) onFixed();
    }

    /// <summary>A page that tells a failure is in view, until disposed, which the notice would only repeat.</summary>
    public IDisposable ShowFailure()
    {
        if (_shownFailures++ == 0) _ = send(ConnectionEvents.ChangeFailureScreen(true));
        var isShown = true;
        return new Subscription(() =>
        {
            if (!isShown) return;
            isShown = false;
            if (--_shownFailures == 0) _ = send(ConnectionEvents.ChangeFailureScreen(false));
        });
    }

    private void Draw()
    {
        if (_strings is not { } strings) return;
        if (_state.IsSessionLost)
        {
            (NoticeButton, NoticeText) = (strings.Get("connection_notice_session_lost_login"), strings.Get("windows_connection_notice_session_lost"));
            return;
        }
        if (_state.Cause is not { } cause)
        {
            (NoticeText, NoticeButton) = ("", "");
            return;
        }
        NoticeButton = strings.Get("connection_notice_understand");
        NoticeText = strings.Get(
            cause == ConnectionCause.SlowNetwork ? "connection_notice_slow" : "windows_connection_notice_saved",
            ConnectionTexts.Title(cause, strings));
    }

    private sealed class Subscription(Action dispose) : IDisposable
    {
        public void Dispose() => dispose();
    }
}
