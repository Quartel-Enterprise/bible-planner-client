using BiblePlanner.Client.Bridge;
using Xunit;

namespace BiblePlanner.Client.Tests;

public sealed class SystemProxyTests
{
    [Theory]
    [InlineData("proxy.example:8080", "proxy.example", 8080)]
    [InlineData("http://proxy.example:8080", "proxy.example", 8080)]
    [InlineData("proxy.example", "proxy.example", 80)]
    [InlineData("http=other:1;https=proxy.example:3128;ftp=other:2", "proxy.example", 3128)]
    public void Reads_the_one_for_https(string server, string host, int port) =>
        Assert.Equal(new SystemProxy(host, port), SystemProxy.Parse(server));

    [Theory]
    [InlineData(null)]
    [InlineData("")]
    [InlineData("http=other:1")]
    [InlineData("socks=other:1080")]
    [InlineData("https=not a host")]
    public void Goes_straight_where_there_is_none(string? server) => Assert.Null(SystemProxy.Parse(server));
}
