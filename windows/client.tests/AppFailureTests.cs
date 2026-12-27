using System.Text.Json;
using BiblePlanner.Client.Bridge;
using Xunit;

namespace BiblePlanner.Client.Tests;

public sealed class AppFailureTests
{
    [Fact]
    public void Names_the_failure_and_where_it_happened()
    {
        var failure = AppFailure.From(Catch(() => throw new InvalidOperationException("boom")));

        Assert.Equal("System.InvalidOperationException", failure.Name);
        Assert.Equal("boom", failure.Message);
        Assert.Contains(failure.Frames, frame => frame.Type == typeof(AppFailureTests).FullName && frame.Method == nameof(Catch));
    }

    [Fact]
    public void Reports_the_first_failure_of_the_ones_that_wrap_it()
    {
        var wrapped = new InvalidOperationException("outer", new IOException("inner"));

        var failure = AppFailure.From(wrapped);

        Assert.Equal("System.IO.IOException", failure.Name);
        Assert.Equal("inner", failure.Message);
    }

    [Fact]
    public void Has_no_frames_when_it_was_never_thrown() => Assert.Empty(AppFailure.From(new IOException("boom")).Frames);

    [Fact]
    public void Crosses_as_the_bridge_reads_it()
    {
        var failure = new AppFailure(
            "appFailure",
            "System.InvalidOperationException",
            "boom",
            [
                new AppFailureFrame("BiblePlanner.App.MainWindow", "StartAsync", 12),
                new AppFailureFrame("BiblePlanner.App.App", "OnLaunched", null),
            ]);

        Assert.Equal(
            """{"type":"appFailure","name":"System.InvalidOperationException","message":"boom","frames":[{"type":"BiblePlanner.App.MainWindow","method":"StartAsync","line":12},{"type":"BiblePlanner.App.App","method":"OnLaunched","line":null}]}""",
            JsonSerializer.Serialize(failure, BridgeJson.Options));
    }

    private static Exception Catch(Action action)
    {
        try
        {
            action();
        }
        catch (Exception exception)
        {
            return exception;
        }
        throw new InvalidOperationException("Nothing was thrown");
    }
}
