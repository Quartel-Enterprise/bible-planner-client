using System.Threading.Channels;
using BiblePlanner.Client.Bridge;
using Xunit;

namespace BiblePlanner.Client.Tests;

public sealed class BridgeClientTests
{
    private const string Ready = """{"type":"ready"}""";
    private readonly FakeTransport _transport = new();
    private readonly BridgeClient _client;

    public BridgeClientTests() => _client = new BridgeClient(_transport, action => action());

    [Fact]
    public async Task Starts_once_the_bridge_is_ready()
    {
        var start = _client.StartAsync();
        Assert.False(start.IsCompleted);

        _transport.Receive(Ready);

        await start.WaitAsync(Timeout, TestContext.Current.CancellationToken);
    }

    [Fact]
    public async Task Hands_each_screen_its_own_states()
    {
        var first = Channel.CreateUnbounded<int>();
        var second = Channel.CreateUnbounded<int>();
        await StartAsync();
        await _client.OpenAsync<Counter>("counter", null, state => first.Writer.TryWrite(state.Value), _ => { }, _ => { });
        await _client.OpenAsync<Counter>("counter", null, state => second.Writer.TryWrite(state.Value), _ => { }, _ => { });

        _transport.Receive("""{"type":"state","id":2,"state":{"value":20}}""");
        _transport.Receive("""{"type":"state","id":1,"state":{"value":10}}""");

        Assert.Equal(20, await ReadAsync(second));
        Assert.Equal(10, await ReadAsync(first));
        Assert.Equal(
            ["""{"type":"open","id":1,"screen":"counter","route":null}""", """{"type":"open","id":2,"screen":"counter","route":null}"""],
            _transport.Sent);
    }

    [Fact]
    public async Task Opens_the_screen_of_a_route_and_hands_it_its_actions_until_it_closes()
    {
        var texts = Channel.CreateUnbounded<string>();
        await StartAsync();
        var screen = await _client.OpenAsync<Counter>(
            "counter",
            7,
            _ => { },
            action => texts.Writer.TryWrite(action.GetProperty("text").GetString()!),
            _ => { });

        _transport.Receive("""{"type":"action","id":1,"action":{"text":"hi"}}""");
        Assert.Equal("hi", await ReadAsync(texts));
        await screen.DisposeAsync();
        _transport.Receive("""{"type":"action","id":1,"action":{"text":"late"}}""");
        var other = await _client.OpenAsync<Counter>(
            "counter",
            null,
            state => texts.Writer.TryWrite($"state {state.Value}"),
            _ => { },
            _ => { });
        _transport.Receive("""{"type":"state","id":2,"state":{"value":2}}""");

        Assert.Equal("state 2", await ReadAsync(texts));
        Assert.Equal("""{"type":"open","id":1,"screen":"counter","route":7}""", _transport.Sent[0]);
    }

    [Fact]
    public async Task Sends_events_and_closes_a_screen_once()
    {
        await StartAsync();
        var screen = await _client.OpenAsync<Counter>("counter", null, _ => { }, _ => { }, _ => { });

        await screen.SendAsync(new { type = "add", value = 2 });
        await screen.DisposeAsync();
        await screen.DisposeAsync();
        await _client.SetForegroundAsync(false);

        Assert.Equal(
            [
                """{"type":"send","id":1,"event":{"type":"add","value":2}}""",
                """{"type":"close","id":1}""",
                """{"type":"foreground","isForeground":false}""",
            ],
            _transport.Sent.Skip(1));
    }

    [Fact]
    public async Task Drops_a_state_that_arrives_after_the_screen_closed()
    {
        var states = new List<int>();
        var failures = Channel.CreateUnbounded<string>();
        _client.Failed += message => failures.Writer.TryWrite(message);
        await StartAsync();
        var screen = await _client.OpenAsync<Counter>("counter", null, state => states.Add(state.Value), _ => { }, _ => { });
        await screen.DisposeAsync();

        _transport.Receive("""{"type":"state","id":1,"state":{"value":1}}""");
        _transport.Receive("""{"type":"failure","id":1,"message":"boom"}""");

        Assert.Equal("boom", await ReadAsync(failures));
        Assert.Empty(states);
    }

    [Fact]
    public async Task Tells_a_screen_that_fails_before_its_first_state_only()
    {
        var states = Channel.CreateUnbounded<int>();
        var openFailures = Channel.CreateUnbounded<string>();
        var failures = Channel.CreateUnbounded<string>();
        _client.Failed += message => failures.Writer.TryWrite(message);
        await StartAsync();
        await _client.OpenAsync<Counter>("counter", null, _ => { }, _ => { }, message => openFailures.Writer.TryWrite(message));
        await _client.OpenAsync<Counter>(
            "counter",
            null,
            state => states.Writer.TryWrite(state.Value),
            _ => { },
            message => openFailures.Writer.TryWrite(message));

        _transport.Receive("""{"type":"failure","id":1,"message":"never opened"}""");
        _transport.Receive("""{"type":"state","id":2,"state":{"value":5}}""");
        _transport.Receive("""{"type":"failure","id":2,"message":"bad event"}""");
        _transport.Receive("""{"type":"failure","id":null,"message":"bad line"}""");

        Assert.Equal("never opened", await ReadAsync(openFailures));
        Assert.Equal(5, await ReadAsync(states));
        Assert.Equal("never opened", await ReadAsync(failures));
        Assert.Equal("bad event", await ReadAsync(failures));
        Assert.Equal("bad line", await ReadAsync(failures));
        Assert.False(openFailures.Reader.TryRead(out _));
    }

    [Fact]
    public async Task Tells_when_the_process_ends_by_itself()
    {
        var stopped = Channel.CreateUnbounded<Exception>();
        _client.Stopped += exception => stopped.Writer.TryWrite(exception);
        await StartAsync();

        _transport.End();

        Assert.IsType<IOException>(await ReadAsync(stopped));
    }

    [Fact]
    public async Task Tells_when_a_screen_cannot_show_a_state()
    {
        var stopped = Channel.CreateUnbounded<Exception>();
        _client.Stopped += exception => stopped.Writer.TryWrite(exception);
        await StartAsync();
        await _client.OpenAsync<Counter>("counter", null, _ => throw new KeyNotFoundException("no text"), _ => { }, _ => { });

        _transport.Receive("""{"type":"state","id":1,"state":{"value":1}}""");

        Assert.IsType<KeyNotFoundException>(await ReadAsync(stopped));
    }

    [Fact]
    public async Task Sends_the_last_event_before_it_closes_and_closes_once()
    {
        await StartAsync();
        var screen = await _client.OpenAsync<Counter>("counter", null, _ => { }, _ => { }, _ => { });

        var send = screen.SendAsync(new { type = "add", value = 1 });
        await _client.DisposeAsync();
        await send;
        await _client.DisposeAsync();

        Assert.Equal("""{"type":"send","id":1,"event":{"type":"add","value":1}}""", _transport.Sent.Last());
    }

    [Fact]
    public async Task Fails_to_start_when_the_process_ends_first()
    {
        var start = _client.StartAsync();

        _transport.End();

        await Assert.ThrowsAsync<IOException>(() => start.WaitAsync(Timeout, TestContext.Current.CancellationToken));
    }

    [Fact]
    public async Task Stays_quiet_when_the_app_closes_it()
    {
        var hasStopped = false;
        _client.Stopped += _ => hasStopped = true;
        await StartAsync();

        await _client.DisposeAsync();
        await _transport.Ended.WaitAsync(Timeout, TestContext.Current.CancellationToken);
        await _client.SetForegroundAsync(true);

        Assert.False(hasStopped);
        Assert.Empty(_transport.Sent);
    }

    [Fact]
    public async Task Hands_a_failure_of_the_app_over()
    {
        await StartAsync();

        await _client.ReportFailureAsync(new IOException("boom"));

        Assert.Equal(
            ["""{"type":"appFailure","name":"System.IO.IOException","message":"boom","frames":[]}"""],
            _transport.Sent);
    }

    [Fact]
    public async Task Tells_once_a_failure_that_arrives_twice()
    {
        await StartAsync();
        var failure = new IOException("boom");

        await _client.ReportFailureAsync(failure);
        await _client.ReportFailureAsync(failure);
        await _client.ReportFailureAsync(new IOException("another"));

        Assert.Equal(2, _transport.Sent.Count);
    }

    [Fact]
    public async Task Reports_a_crash_that_blocks_the_thread_of_a_write_in_progress()
    {
        await StartAsync();
        var gate = new TaskCompletionSource(TaskCreationOptions.RunContinuationsAsynchronously);
        _transport.Gate = gate.Task;
        var previous = SynchronizationContext.Current;
        SynchronizationContext.SetSynchronizationContext(new BlockedContext());
        Task writing;
        Task reporting;
        try
        {
            writing = _client.SetForegroundAsync(true);
            reporting = _client.ReportFailureAsync(new IOException("boom"));
        }
        finally
        {
            SynchronizationContext.SetSynchronizationContext(previous);
        }

        gate.SetResult();
        await Task.WhenAll(writing, reporting).WaitAsync(Timeout, TestContext.Current.CancellationToken);

        Assert.Equal(2, _transport.Sent.Count);
    }

    [Fact]
    public async Task Gives_up_on_a_report_the_process_never_reads()
    {
        await StartAsync();
        _transport.Gate = new TaskCompletionSource().Task;

        await _client.ReportFailureAsync(new IOException("boom")).WaitAsync(Timeout, TestContext.Current.CancellationToken);

        Assert.Empty(_transport.Sent);
    }

    private static TimeSpan Timeout => TimeSpan.FromSeconds(5);

    private static async Task<T> ReadAsync<T>(Channel<T> channel) =>
        await channel.Reader.ReadAsync(TestContext.Current.CancellationToken).AsTask().WaitAsync(Timeout, TestContext.Current.CancellationToken);

    private Task StartAsync()
    {
        _transport.Receive(Ready);
        return _client.StartAsync().WaitAsync(Timeout, TestContext.Current.CancellationToken);
    }

    /// <summary>The UI thread while a crash holds it: nothing given to it ever runs.</summary>
    private sealed class BlockedContext : SynchronizationContext
    {
        public override void Post(SendOrPostCallback callback, object? state)
        {
        }
    }

    private sealed record Counter(int Value);

    private sealed class FakeTransport : IBridgeTransport
    {
        private readonly Channel<string> _lines = Channel.CreateUnbounded<string>();
        private readonly TaskCompletionSource _ended = new(TaskCreationOptions.RunContinuationsAsynchronously);

        public List<string> Sent { get; } = [];
        public Task Ended => _ended.Task;

        public void Receive(string line) => _lines.Writer.TryWrite(line);

        public void End() => _lines.Writer.TryComplete();

        public async Task<string?> ReadLineAsync()
        {
            if (await _lines.Reader.WaitToReadAsync()) return await _lines.Reader.ReadAsync();
            _ended.TrySetResult();
            return null;
        }

        /// <summary>What a write waits for, as one to a process that is slow to read.</summary>
        public Task Gate { get; set; } = Task.CompletedTask;

        public async Task WriteLineAsync(string line)
        {
            await Gate.ConfigureAwait(false);
            Sent.Add(line);
        }

        public ValueTask DisposeAsync()
        {
            End();
            return ValueTask.CompletedTask;
        }
    }
}
