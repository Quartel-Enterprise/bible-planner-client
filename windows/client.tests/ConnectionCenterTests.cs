using BiblePlanner.Client.Connection;
using Xunit;

namespace BiblePlanner.Client.Tests;

public sealed class ConnectionCenterTests
{
    private readonly Recorder _shared = new();
    private readonly ConnectionCenter _center;

    public ConnectionCenterTests()
    {
        _center = new ConnectionCenter(_shared.SendAsync);
        _center.UpdateTexts(Recorder.Texts().Strings);
    }

    [Theory]
    [InlineData(ConnectionCause.Server, "Our server is having trouble. What you marked is saved on this PC.")]
    [InlineData(ConnectionCause.Offline, "You're offline. What you marked is saved on this PC.")]
    [InlineData(ConnectionCause.SlowNetwork, "Your internet is slow. Some screens may take a while.")]
    [InlineData(ConnectionCause.WrongClock, "This PC's date and time are wrong. What you marked is saved on this PC.")]
    public async Task Tells_an_outage_and_explains_it(ConnectionCause cause, string text)
    {
        _center.Update(new ConnectionState(cause, IsSessionLost: false));
        await _center.ActOnNoticeAsync();

        Assert.Equal((text, "Learn more"), (_center.NoticeText, _center.NoticeButton));
        Assert.Equal(["""{"type":"understand"}"""], _shared.Sent);
    }

    [Theory]
    [InlineData(null)]
    [InlineData(ConnectionCause.Offline)]
    public async Task Tells_the_end_of_the_session_first_and_signs_in_again(ConnectionCause? cause)
    {
        _center.Update(new ConnectionState(cause, IsSessionLost: true));
        await _center.ActOnNoticeAsync();

        Assert.Equal(
            ("Your session ended. What you marked is saved on this PC.", "Log in"),
            (_center.NoticeText, _center.NoticeButton));
        Assert.Equal(["""{"type":"login"}"""], _shared.Sent);
    }

    [Fact]
    public void Takes_the_notice_away_once_nothing_is_wrong()
    {
        _center.Update(new ConnectionState(ConnectionCause.Server, IsSessionLost: false));

        _center.Update(new ConnectionState(null, IsSessionLost: false));

        Assert.Equal(("", ""), (_center.NoticeText, _center.NoticeButton));
    }

    [Fact]
    public void Writes_the_notice_in_the_language_that_comes_later()
    {
        var center = new ConnectionCenter(_shared.SendAsync);
        center.Update(new ConnectionState(ConnectionCause.SlowNetwork, IsSessionLost: false));
        Assert.Equal("", center.NoticeText);

        center.UpdateTexts(Recorder.Texts("pt-BR").Strings);

        Assert.Equal("Entenda", center.NoticeButton);
        Assert.EndsWith("Algumas telas podem demorar.", center.NoticeText, StringComparison.Ordinal);
    }

    [Fact]
    public async Task Opens_the_page_about_a_trouble()
    {
        await _center.OpenTroubleAsync(ConnectionCause.Unconfirmed);

        Assert.Equal(["""{"type":"openTrouble","cause":"Unconfirmed"}"""], _shared.Sent);
    }

    [Fact]
    public void Gives_each_watch_its_own_number()
    {
        using var first = _center.Watch(ConnectionCause.Offline, isCostly: false, () => { });
        using var second = _center.Watch(ConnectionCause.Server, isCostly: true, () => { });

        Assert.Equal(
            [
                """{"type":"watch","watch":1,"cause":"Offline","isCostly":false}""",
                """{"type":"watch","watch":2,"cause":"Server","isCostly":true}""",
            ],
            _shared.Sent);
    }

    [Fact]
    public void Runs_only_the_action_of_the_watch_that_was_fixed()
    {
        var ran = new List<string>();
        using var first = _center.Watch(ConnectionCause.Offline, isCostly: false, () => ran.Add("first"));
        using var second = _center.Watch(ConnectionCause.Offline, isCostly: false, () => ran.Add("second"));

        _center.Handle(new ConnectionAction(ConnectionAction.Fixed, 2));
        _center.Handle(new ConnectionAction(ConnectionAction.Fixed, 2));
        _center.Handle(new ConnectionAction(ConnectionAction.Fixed, 9));
        _center.Handle(new ConnectionAction("other", 1));

        Assert.Equal(["second", "second"], ran);
    }

    [Fact]
    public void Stops_a_watch_once_when_it_is_disposed()
    {
        var runs = 0;
        var watch = _center.Watch(ConnectionCause.Server, isCostly: false, () => runs++);
        _shared.Sent.Clear();

        watch.Dispose();
        watch.Dispose();
        _center.Handle(new ConnectionAction(ConnectionAction.Fixed, 1));

        Assert.Equal(0, runs);
        Assert.Equal(["""{"type":"unwatch","watch":1}"""], _shared.Sent);
    }

    [Fact]
    public void Hides_the_notice_while_any_failure_is_in_view_and_says_so_once_per_change()
    {
        var first = _center.ShowFailure();
        var second = _center.ShowFailure();
        first.Dispose();
        first.Dispose();
        Assert.Equal(["""{"type":"failureScreen","isShown":true}"""], _shared.Sent);

        second.Dispose();
        _center.ShowFailure();

        Assert.Equal(
            [
                """{"type":"failureScreen","isShown":true}""",
                """{"type":"failureScreen","isShown":false}""",
                """{"type":"failureScreen","isShown":true}""",
            ],
            _shared.Sent);
    }
}
