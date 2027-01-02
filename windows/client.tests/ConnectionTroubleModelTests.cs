using System.Globalization;
using BiblePlanner.Client.Connection;
using Xunit;

namespace BiblePlanner.Client.Tests;

public sealed class ConnectionTroubleModelTests
{
    private const long LastAttemptAtMillis = 1_790_000_000_000;

    private static readonly ConnectionTroubleState Server =
        new(ConnectionCause.Server, IsSignedIn: true, LastAttemptAtMillis: null, IsRetrying: false);

    private readonly ConnectionTroubleModel _model = new(TimeZoneInfo.Utc);

    public ConnectionTroubleModelTests() => _model.UpdateTexts(Recorder.Texts().Strings);

    [Fact]
    public void Says_what_is_wrong_and_what_still_works()
    {
        _model.Update(Server);

        Assert.Equal(("Our server is having trouble", "server", ""), (_model.Title, _model.Drawing, _model.Button));
        Assert.StartsWith("It isn't your internet.", _model.Message, StringComparison.Ordinal);
        Assert.Equal(("Try again", "Close", ""), (_model.RetryText, _model.CloseText, _model.LastAttempt));
        Assert.Equal((false, false), (_model.IsResolved, _model.IsRetrying));
        Assert.Equal(["Still working", "Saved on this PC", "Needs the connection"], _model.Facts.Select(fact => fact.Title));
        Assert.Equal("What you mark and write goes to your account when the connection is back.", _model.Facts[1].Text);
    }

    [Fact]
    public void Says_where_what_is_written_stays_without_an_account()
    {
        _model.Update(Server with { IsSignedIn = false });

        Assert.Equal("What you mark and write stays here. When you sign in, it goes to your account.", _model.Facts[1].Text);
    }

    [Theory]
    [InlineData(ConnectionCause.Server, false)]
    [InlineData(ConnectionCause.Offline, false)]
    [InlineData(ConnectionCause.SlowNetwork, false)]
    [InlineData(ConnectionCause.CaptivePortal, false)]
    [InlineData(ConnectionCause.WrongClock, false)]
    [InlineData(ConnectionCause.Unconfirmed, true)]
    public void Gives_tips_only_when_nothing_confirms_where_the_trouble_is(ConnectionCause cause, bool hasTips)
    {
        _model.Update(Server with { Cause = cause });

        Assert.Equal(hasTips, _model.Facts.Any(fact => fact.Title == "What you can try"));
    }

    [Theory]
    [InlineData(ConnectionCause.Offline, "Connect to the internet")]
    [InlineData(ConnectionCause.CaptivePortal, "Open the network sign-in")]
    [InlineData(ConnectionCause.WrongClock, "Open date and time")]
    public void Offers_what_fixes_it_in_Windows(ConnectionCause cause, string button)
    {
        _model.Update(Server with { Cause = cause });

        Assert.Equal(button, _model.Button);
    }

    [Fact]
    public void Says_it_is_trying()
    {
        _model.Update(Server with { IsRetrying = true });

        Assert.Equal((true, "Trying…"), (_model.IsRetrying, _model.RetryText));
    }

    [Theory]
    [InlineData("en")]
    [InlineData("pt-BR")]
    public void Tells_when_it_last_tried_in_the_time_of_the_computer(string locale)
    {
        var zone = TimeZoneInfo.CreateCustomTimeZone("test", TimeSpan.FromHours(-3), "test", "test");
        var model = new ConnectionTroubleModel(zone);
        var strings = Recorder.Texts(locale).Strings;
        model.UpdateTexts(strings);

        model.Update(Server with { LastAttemptAtMillis = LastAttemptAtMillis });

        // 2026-09-21T14:13:20Z, three hours behind.
        var time = new DateTime(2026, 9, 21, 11, 13, 20).ToString("t", new CultureInfo(locale));
        Assert.Equal(strings.Get("connection_trouble_last_attempt", time), model.LastAttempt);
        Assert.Contains(time, model.LastAttempt, StringComparison.Ordinal);
    }

    [Fact]
    public void Says_the_connection_is_back_once_there_is_no_cause()
    {
        _model.Update(Server with { Cause = ConnectionCause.Offline, LastAttemptAtMillis = LastAttemptAtMillis });

        _model.Update(Server with { Cause = null });

        Assert.Equal(
            (true, "The connection is working again", "The connection is back.", "Close"),
            (_model.IsResolved, _model.Title, _model.Message, _model.CloseText));
        Assert.Equal(("", "", "", ""), (_model.Drawing, _model.Button, _model.RetryText, _model.LastAttempt));
        Assert.Empty(_model.Facts);
    }

    [Fact]
    public void Draws_once_the_texts_come_after_the_state()
    {
        var model = new ConnectionTroubleModel(TimeZoneInfo.Utc);
        model.Update(Server);
        Assert.Equal("", model.Title);

        model.UpdateTexts(Recorder.Texts("es").Strings);

        Assert.NotEqual("", model.Title);
        Assert.Equal("Guardado en este PC", model.Facts[1].Title);
    }

    [Fact]
    public void Keeps_the_facts_on_screen_while_they_stay_the_same()
    {
        _model.Update(Server);
        var facts = _model.Facts;

        _model.Update(Server with { IsRetrying = true });

        Assert.Same(facts, _model.Facts);
    }
}
