using System.Text.Json;
using System.Threading.Channels;
using BiblePlanner.Client.Bridge;

namespace BiblePlanner.CoverCheck;

/// <summary>Stands for the shared code's process: it has the same cover for every book but one.</summary>
internal sealed class FakeBridge : IBridgeTransport
{
    public const string BookWithoutCover = "AMO";

    private static readonly string Colored = Drawing.Create(isGrey: false);
    private static readonly string Grey = Drawing.Create(isGrey: true);
    private readonly Channel<string> _lines = Channel.CreateUnbounded<string>();
    private int _opened;
    private int _closed;

    public int OpenScreens => _opened - _closed;
    public int ClosedScreens => _closed;

    public async Task<string?> ReadLineAsync() =>
        await _lines.Reader.WaitToReadAsync() ? await _lines.Reader.ReadAsync() : null;

    public Task WriteLineAsync(string line)
    {
        using var request = JsonDocument.Parse(line);
        switch (request.RootElement.GetProperty("type").GetString())
        {
            case "open":
                Interlocked.Increment(ref _opened);
                break;
            case "close":
                Interlocked.Increment(ref _closed);
                break;
            case "send":
                var shown = request.RootElement.GetProperty("event");
                var book = shown.GetProperty("book").GetString();
                var hasCover = book != BookWithoutCover;
                _lines.Writer.TryWrite(JsonSerializer.Serialize(new
                {
                    type = "state",
                    id = request.RootElement.GetProperty("id").GetInt32(),
                    state = new
                    {
                        book,
                        kind = shown.GetProperty("kind").GetString(),
                        colored = hasCover ? Colored : null,
                        grey = hasCover ? Grey : null,
                    },
                }));
                break;
        }
        return Task.CompletedTask;
    }

    public ValueTask DisposeAsync()
    {
        _lines.Writer.TryComplete();
        return ValueTask.CompletedTask;
    }
}
