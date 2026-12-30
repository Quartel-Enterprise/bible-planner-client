using BiblePlanner.Client.App;
using Xunit;

namespace BiblePlanner.Client.Tests;

public sealed class OpenableAddressTests
{
    [Fact]
    public void Opens_the_review_form_the_bridge_sends() =>
        Assert.Equal(OpenableAddress.StoreReview, File.ReadAllText(Path.Combine(AppContext.BaseDirectory, "contract", "store-review-link.txt")).Trim());

    [Theory]
    [InlineData("https://bibleplanner.app/privacy?lang=pt")]
    [InlineData("ms-windows-store://review/?ProductId=9PLK9PWG0G7W")]
    public void Opens_a_web_page_and_the_apps_review_form(string url) =>
        Assert.Equal(url, OpenableAddress.From(url)?.OriginalString);

    [Theory]
    [InlineData(null)]
    [InlineData("")]
    [InlineData("/privacy")]
    [InlineData("http://bibleplanner.app")]
    [InlineData("file:///C:/Windows/System32/cmd.exe")]
    [InlineData("ms-settings:notifications")]
    [InlineData("ms-windows-store://review/?ProductId=9WZDNCRFJ3TJ")]
    [InlineData("ms-windows-store://review/?ProductId=9PLK9PWG0G7W&action=install")]
    [InlineData("ms-windows-store://pdp/?ProductId=9PLK9PWG0G7W")]
    public void Opens_nothing_else(string? url) => Assert.Null(OpenableAddress.From(url));
}
