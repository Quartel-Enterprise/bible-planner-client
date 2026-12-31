using System.Threading.Channels;
using BiblePlanner.Client.Bridge;

namespace BiblePlanner.Client.Tests;

/// <summary>Stands for the process of the shared code, line by line.</summary>
internal sealed class FakeTransport : IBridgeTransport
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
