using BiblePlanner.Client.App;
using Xunit;

namespace BiblePlanner.Client.Tests;

public sealed class OpenableAddressTests
{
    [Fact]
    public void Opens_the_review_form_the_bridge_sends() =>
        Assert.Equal(OpenableAddress.StoreReview, File.ReadAllText(ContractTests.PathOf("store-review-link.txt")).Trim());

    [Theory]
    [InlineData("https://bibleplanner.app/privacy?lang=pt")]
    [InlineData("ms-windows-store://review/?ProductId=9PLK9PWG0G7W")]
    [InlineData("ms-settings:network-wifi")]
    [InlineData("ms-settings:dateandtime")]
    [InlineData("ms-settings:storagesense")]
    [InlineData("http://www.msftconnecttest.com/redirect")]
    public void Opens_a_web_page_the_apps_review_form_and_what_fixes_a_failure(string url) =>
        Assert.True(OpenableAddress.Allows(new Uri(url)));

    [Theory]
    [InlineData("http://bibleplanner.app")]
    [InlineData("file:///C:/Windows/System32/cmd.exe")]
    [InlineData("ms-settings:notifications")]
    [InlineData("ms-settings:network-proxy")]
    [InlineData("ms-settings:")]
    [InlineData("http://www.msftconnecttest.com/connecttest.txt")]
    [InlineData("http://www.msftconnecttest.com/redirect?to=elsewhere")]
    [InlineData("http://msftconnecttest.com/redirect")]
    [InlineData("ms-windows-store://review/?ProductId=9WZDNCRFJ3TJ")]
    [InlineData("ms-windows-store://review/?ProductId=9PLK9PWG0G7W&action=install")]
    [InlineData("ms-windows-store://pdp/?ProductId=9PLK9PWG0G7W")]
    public void Opens_nothing_else(string url) => Assert.False(OpenableAddress.Allows(new Uri(url)));
}
