using BiblePlanner.Client.Bridge;
using BiblePlanner.Client.Covers;
using Xunit;

namespace BiblePlanner.Client.Tests;

public sealed class CoverFeedTests
{
    private const string OpenFirst = """{"type":"open","id":1,"screen":"cover","route":null}""";
    private const string CloseFirst = """{"type":"close","id":1}""";
    private const string ShowRuth = """{"type":"send","id":1,"event":{"type":"show","book":"RUT","kind":"BOOK"}}""";
    private const string ShowAmos = """{"type":"send","id":1,"event":{"type":"show","book":"AMO","kind":"BOOK"}}""";

    private readonly FakeTransport _transport = new();
    private readonly List<string?> _files = [];
    private readonly CoverFeed _feed;

    public CoverFeedTests() =>
        _feed = new CoverFeed(new BridgeClient(_transport, action => action()), files => _files.Add(files.Colored));

    [Fact]
    public async Task Asks_once_for_the_cover_it_shows()
    {
        await _feed.ShowAsync("RUT", CoverKind.BOOK);
        await _feed.ShowAsync("RUT", CoverKind.BOOK);

        Assert.Equal([OpenFirst, ShowRuth], _transport.Sent);
    }

    [Fact]
    public async Task Leaves_out_the_files_of_a_cover_it_no_longer_shows()
    {
        var start = _feed.Bridge.StartAsync();
        await _feed.ShowAsync("RUT", CoverKind.BOOK);
        await _feed.ShowAsync("AMO", CoverKind.BOOK);

        Receive("null", "null");
        Receive("\"RUT\"", "\"ruth\"");
        Receive("\"AMO\"", "\"amos\"");
        _transport.Receive("""{"type":"ready"}""");
        await start.WaitAsync(TimeSpan.FromSeconds(5), TestContext.Current.CancellationToken);

        Assert.Equal([OpenFirst, ShowRuth, ShowAmos], _transport.Sent);
        Assert.Equal(["amos"], _files);
    }

    [Fact]
    public async Task Tells_there_is_no_cover_when_its_screen_does_not_open()
    {
        var start = _feed.Bridge.StartAsync();
        await _feed.ShowAsync("RUT", CoverKind.BOOK);

        _transport.Receive("""{"type":"failure","id":1,"message":"no such screen"}""");
        _transport.Receive("""{"type":"ready"}""");
        await start.WaitAsync(TimeSpan.FromSeconds(5), TestContext.Current.CancellationToken);

        Assert.Equal([null], _files);
    }

    [Fact]
    public async Task Asks_for_nothing_when_let_go_while_its_screen_opens()
    {
        var gate = new TaskCompletionSource();
        _transport.Gate = gate.Task;
        var show = _feed.ShowAsync("RUT", CoverKind.BOOK);

        var close = _feed.CloseAsync();
        gate.SetResult();
        await Task.WhenAll(show, close);

        Assert.Equal([OpenFirst, CloseFirst], _transport.Sent);
    }

    [Fact]
    public async Task Opens_another_screen_after_being_let_go()
    {
        await _feed.ShowAsync("RUT", CoverKind.BOOK);
        await _feed.CloseAsync();
        await _feed.ShowAsync("RUT", CoverKind.BOOK);

        Assert.Equal(CloseFirst, _transport.Sent[2]);
        Assert.Contains("\"id\":2", _transport.Sent[4]);
    }

    private void Receive(string book, string colored) => _transport.Receive(
        $$$"""{"type":"state","id":1,"state":{"book":{{{book}}},"kind":{{{(book == "null" ? "null" : "\"BOOK\"")}}},"colored":{{{colored}}},"grey":null}}""");
}
