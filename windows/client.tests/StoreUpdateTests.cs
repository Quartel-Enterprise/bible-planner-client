using BiblePlanner.Client.Store;
using Xunit;

namespace BiblePlanner.Client.Tests;

public sealed class StoreUpdateTests
{
    [Theory]
    [InlineData("2.18.0.0", "2.18.0")]
    [InlineData("2.17.1.0", "2.17.1")]
    [InlineData("3.0.0.0", "3.0.0")]
    public void Tells_a_version_above_the_one_running(string offered, string version) =>
        Assert.Equal(version, StoreUpdate.VersionOf(new Version(offered), new Version("2.17.0.0")));

    [Theory]
    [InlineData("2.17.0.0")]
    [InlineData("2.9.0.0")]
    public void Tells_none_that_is_not(string offered) =>
        Assert.Null(StoreUpdate.VersionOf(new Version(offered), new Version("2.17.0.0")));
}
