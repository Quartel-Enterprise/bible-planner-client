using BiblePlanner.Client.App;
using BiblePlanner.Client.Connection;
using BiblePlanner.Client.Localization;
using Xunit;

namespace BiblePlanner.Client.Tests;

public sealed class ConnectionFailureTests
{
    private const string Subject = "It didn't load.";
    private static readonly AppStrings Strings = new("en");

    [Theory]
    [InlineData(ConnectionCause.Server, "Our server is having trouble", "server", "The app tries again by itself.")]
    [InlineData(ConnectionCause.Unconfirmed, "We couldn't reach the server", "unconfirmed", "The app tries again by itself.")]
    [InlineData(ConnectionCause.SlowNetwork, "Your internet is slow", "slow_network", "The app tries again by itself.")]
    public void Tries_again_with_its_button_what_the_person_cannot_fix(
        ConnectionCause cause, string title, string drawing, string autoRetry)
    {
        var failure = ConnectionFailure.Of(cause, Subject, Strings);

        Assert.Equal((cause, title, drawing), (failure.Cause, failure.Title, failure.Drawing));
        Assert.Equal((FailureButton.Retry, "Try again", ""), (failure.Button, failure.ButtonText, failure.RetryNowText));
        Assert.Equal((autoRetry, "What's going on", ""), (failure.AutoRetryText, failure.ExplainText, failure.ReadDownloadedText));
        Assert.Equal($"{Subject} {ConnectionTexts.Message(cause, Strings)}", failure.Message);
        Assert.Null(ConnectionTexts.FixAddress(cause));
    }

    [Theory]
    [InlineData(
        ConnectionCause.Offline, "You're offline", "offline", "Connect to the internet",
        "The app tries again when the internet is back.", "ms-settings:network-wifi")]
    [InlineData(
        ConnectionCause.CaptivePortal, "This network asks you to sign in", "captive_portal", "Open the network sign-in",
        "The app tries again when the internet is back.", "http://www.msftconnecttest.com/redirect")]
    [InlineData(
        ConnectionCause.WrongClock, "This PC's date and time are wrong", "wrong_clock", "Open date and time",
        "The app tries again when you come back.", "ms-settings:dateandtime")]
    public void Opens_what_fixes_it_and_keeps_another_try_as_a_link(
        ConnectionCause cause, string title, string drawing, string button, string autoRetry, string address)
    {
        var failure = ConnectionFailure.Of(cause, Subject, Strings);

        Assert.Equal((title, drawing), (failure.Title, failure.Drawing));
        Assert.Equal((FailureButton.Fix, button, "Try now"), (failure.Button, failure.ButtonText, failure.RetryNowText));
        Assert.Equal(autoRetry, failure.AutoRetryText);
        var opened = ConnectionTexts.FixAddress(cause)!;
        Assert.Equal(address, opened.OriginalString);
        Assert.True(OpenableAddress.Allows(opened));
    }

    [Theory]
    [InlineData(ConnectionCause.Server, false)]
    [InlineData(ConnectionCause.Unconfirmed, false)]
    [InlineData(ConnectionCause.SlowNetwork, false)]
    [InlineData(ConnectionCause.Offline, true)]
    [InlineData(ConnectionCause.CaptivePortal, true)]
    [InlineData(ConnectionCause.WrongClock, true)]
    public void Promises_to_repeat_an_AI_request_only_where_the_person_can_fix_it(ConnectionCause cause, bool isPromised)
    {
        var failure = ConnectionFailure.Of(cause, Subject, Strings, isCostly: true);

        Assert.True(failure.IsCostly);
        Assert.Equal(isPromised, failure.AutoRetryText != "");
    }

    [Theory]
    [InlineData(ConnectionCause.Server)]
    [InlineData(ConnectionCause.Offline)]
    public void Promises_nothing_for_what_is_not_repeated_by_itself(ConnectionCause cause)
    {
        var failure = ConnectionFailure.Of(cause, Subject, Strings, retriesByItself: false);

        Assert.Equal(("", false), (failure.AutoRetryText, failure.RetriesByItself));
    }

    [Fact]
    public void Offers_the_downloaded_version_instead_of_the_page_about_the_trouble()
    {
        var failure = ConnectionFailure.Of(ConnectionCause.Offline, Subject, Strings, canReadDownloaded: true);

        Assert.Equal(("Read in a downloaded version", ""), (failure.ReadDownloadedText, failure.ExplainText));
    }

    [Fact]
    public void Says_the_message_the_page_has_of_its_own()
    {
        var failure = ConnectionFailure.Of(ConnectionCause.Server, Subject, Strings, message: "Another text.");

        Assert.Equal("It didn't load. Another text.", failure.Message);
    }

    [Theory]
    [InlineData(false, "")]
    [InlineData(true, "Read in a downloaded version")]
    public void Asks_to_free_space_on_a_full_disk(bool canReadDownloaded, string readDownloaded)
    {
        var failure = ConnectionFailure.Storage(Strings, canReadDownloaded);

        Assert.Equal((null, "no_storage", "This PC is out of space"), (failure.Cause, failure.Drawing, failure.Title));
        Assert.Equal("This chapter didn't fit. Free up space and try again.", failure.Message);
        Assert.Equal((FailureButton.FreeSpace, "Free up space", "Try now"), (failure.Button, failure.ButtonText, failure.RetryNowText));
        Assert.Equal((readDownloaded, "", ""), (failure.ReadDownloadedText, failure.ExplainText, failure.AutoRetryText));
        Assert.False(failure.RetriesByItself);
    }

    [Theory]
    [InlineData("en")]
    [InlineData("pt-BR")]
    [InlineData("es")]
    public void Has_every_text_of_every_cause_in_every_language(string locale)
    {
        var strings = new AppStrings(locale);

        Assert.All(
            Enum.GetValues<ConnectionCause>(),
            cause => Assert.NotEqual("", ConnectionFailure.Of(cause, Subject, strings).AutoRetryText));
        Assert.NotEqual("", ConnectionFailure.Storage(strings, canReadDownloaded: true).Message);
    }

    [Fact]
    public void Tries_again_on_return_only_what_is_fixed_away_from_the_app() => Assert.Equal(
        [ConnectionCause.CaptivePortal, ConnectionCause.WrongClock],
        Enum.GetValues<ConnectionCause>().Where(ConnectionTexts.IsRetriedOnReturn).Order());
}
