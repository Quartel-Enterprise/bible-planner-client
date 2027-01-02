using System.Text.Json;

namespace BiblePlanner.Client.Bridge;

/// <summary>
/// The app's side of docs/architecture/windows-app.md: opens screens of the shared code and hands their states over.
/// Every callback runs through <paramref name="post"/>, which the app points at its UI thread.
/// </summary>
public sealed class BridgeClient(IBridgeTransport transport, Action<Action> post) : IAsyncDisposable
{
    private static readonly TimeSpan ReportTimeout = TimeSpan.FromSeconds(2);
    private static readonly TimeSpan LastWriteTimeout = TimeSpan.FromSeconds(5);
    private readonly Dictionary<int, Action<JsonElement>> _screens = [];
    private readonly Dictionary<int, Action<JsonElement>> _actions = [];
    // The screens that showed nothing yet, with what to do when they never will.
    private readonly Dictionary<int, Action<string>> _opening = [];
    private readonly SemaphoreSlim _writes = new(1, 1);
    private readonly TaskCompletionSource _ready = new(TaskCreationOptions.RunContinuationsAsynchronously);
    private readonly Lock _gate = new();
    private Exception? _lastReported;
    private int _lastId;
    private volatile bool _isDisposed;

    /// <summary>The process ended without being asked to, or sent something this app can't read.</summary>
    public event Action<Exception>? Stopped;

    /// <summary>A request the shared code couldn't answer. The other screens go on.</summary>
    public event Action<string>? Failed;

    /// <summary>Completes once the shared code takes requests.</summary>
    public Task StartAsync()
    {
        _ = Task.Run(ReadAsync);
        return _ready.Task;
    }

    /// <param name="screen">The name the bridge has the screen under.</param>
    /// <param name="route">The id of the back stack's entry the screen draws, null for a screen of none.</param>
    /// <param name="onState">Takes the first state and every later one.</param>
    /// <param name="onAction">Takes what happens once, such as a notice to show.</param>
    /// <param name="onOpenFailed">Told when the screen failed before its first state, so nothing waits for it.</param>
    public async Task<BridgeScreen> OpenAsync<TState>(
        string screen,
        int? route,
        Action<TState> onState,
        Action<JsonElement> onAction,
        Action<string> onOpenFailed)
    {
        int id;
        lock (_gate)
        {
            var newId = ++_lastId;
            _screens[newId] = json =>
            {
                var state = json.Deserialize<TState>(BridgeJson.Options)
                            ?? throw new JsonException($"The state of {screen} is null");
                PostToScreen(newId, () => onState(state));
            };
            _actions[newId] = json =>
            {
                // The line's document is gone by the time the UI thread reads it.
                var action = json.Clone();
                PostToScreen(newId, () => onAction(action));
            };
            _opening[newId] = onOpenFailed;
            id = newId;
        }
        await WriteAsync(new { type = "open", id, screen, route });
        return new BridgeScreen(id, this);
    }

    /// <summary>Tells that the person came back to the window, which was on screen behind another one.</summary>
    public Task SetReturnedAsync() => WriteAsync(new { type = "returned" });

    public Task SetForegroundAsync(bool isForeground) => WriteAsync(new { type = "foreground", isForeground });

    /// <summary>
    /// Hands over what went wrong in the app, for the shared code's process to report. It gives up on a process that
    /// hangs, and tells once a failure that reaches the app by two ways.
    /// </summary>
    public async Task ReportFailureAsync(Exception exception, string? details = null)
    {
        if (ReferenceEquals(Interlocked.Exchange(ref _lastReported, exception), exception)) return;
        await Task.WhenAny(WriteAsync(AppFailure.From(exception, details)), Task.Delay(ReportTimeout)).ConfigureAwait(false);
    }

    public async ValueTask DisposeAsync()
    {
        // After the write in progress, so the last event (a day marked right before closing) is whole and still sent.
        // One to a process that hangs never ends, and the process is ended by force then.
        var isWritten = await _writes.WaitAsync(LastWriteTimeout);
        try
        {
            if (_isDisposed) return;
            _isDisposed = true;
        }
        finally
        {
            if (isWritten) _writes.Release();
        }
        await transport.DisposeAsync();
    }

    internal Task SendAsync(int id, object screenEvent) => WriteAsync(new { type = "send", id, @event = screenEvent });

    internal async Task CloseAsync(int id)
    {
        lock (_gate)
        {
            _opening.Remove(id);
            _actions.Remove(id);
            if (!_screens.Remove(id)) return;
        }
        await WriteAsync(new { type = "close", id });
    }

    private void PostToScreen(int id, Action show) => post(() =>
    {
        // A message already on its way when the screen closed must not reach it.
        if (!IsOpen(id)) return;
        try
        {
            show();
        }
        catch (Exception exception)
        {
            // One the screen can't show stops the app as one it can't read does, instead of crashing it.
            if (!_isDisposed) Stopped?.Invoke(exception);
        }
    });

    private bool IsOpen(int id)
    {
        lock (_gate) return _screens.ContainsKey(id);
    }

    // Never back to the UI thread, which a crash blocks while it is reported: a write in progress has to end without it.
    private async Task WriteAsync(object request)
    {
        await _writes.WaitAsync().ConfigureAwait(false);
        try
        {
            if (!_isDisposed)
            {
                await transport.WriteLineAsync(JsonSerializer.Serialize(request, BridgeJson.Options)).ConfigureAwait(false);
            }
        }
        catch (Exception exception) when (exception is IOException or ObjectDisposedException or InvalidOperationException)
        {
            // The process is gone: the end of what it writes, which ReadAsync sees, is what tells the app.
        }
        finally
        {
            _writes.Release();
        }
    }

    private async Task ReadAsync()
    {
        try
        {
            while (await transport.ReadLineAsync() is { } line) Handle(line);
            throw new IOException("The process of the shared code ended");
        }
        catch (Exception exception)
        {
            _ready.TrySetException(exception);
            // Seen here, so a window closed before the process was ready leaves no unobserved exception.
            _ = _ready.Task.Exception;
            if (!_isDisposed) post(() => Stopped?.Invoke(exception));
        }
    }

    private void Handle(string line)
    {
        using var document = JsonDocument.Parse(line);
        var message = document.RootElement;
        switch (message.GetProperty("type").GetString())
        {
            case "ready":
                _ready.TrySetResult();
                break;
            case "state":
                HandleState(message.GetProperty("id").GetInt32(), message.GetProperty("state"));
                break;
            case "action":
                HandleAction(message.GetProperty("id").GetInt32(), message.GetProperty("action"));
                break;
            case "failure":
                var id = message.GetProperty("id");
                HandleFailure(
                    id.ValueKind == JsonValueKind.Null ? null : id.GetInt32(),
                    message.GetProperty("message").GetString() ?? "");
                break;
        }
    }

    private void HandleState(int id, JsonElement state)
    {
        Action<JsonElement>? onState;
        lock (_gate)
        {
            _screens.TryGetValue(id, out onState);
            _opening.Remove(id);
        }
        onState?.Invoke(state);
    }

    private void HandleAction(int id, JsonElement action)
    {
        Action<JsonElement>? onAction;
        lock (_gate) _actions.TryGetValue(id, out onAction);
        onAction?.Invoke(action);
    }

    private void HandleFailure(int? id, string text)
    {
        Action<string>? onOpenFailed = null;
        lock (_gate)
        {
            if (id is { } screenId && _opening.Remove(screenId, out onOpenFailed))
            {
                _screens.Remove(screenId);
                _actions.Remove(screenId);
            }
        }
        post(() =>
        {
            Failed?.Invoke(text);
            onOpenFailed?.Invoke(text);
        });
    }
}
