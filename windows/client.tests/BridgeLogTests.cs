using BiblePlanner.Client.Bridge;
using Xunit;

namespace BiblePlanner.Client.Tests;

public sealed class BridgeLogTests
{
    [Fact]
    public async Task Reads_to_the_end_when_the_disk_is_full()
    {
        var errors = new StringReader("one\ntwo\nthree");

        await BridgeProcess.CopyLogAsync(errors, new FullDisk());

        Assert.Equal(-1, errors.Peek());
    }

    [Fact]
    public async Task Reads_to_the_end_of_a_log_too_long_to_keep()
    {
        var errors = new StringReader("one\ntwo\nthree");
        var log = new StringWriter { NewLine = "\n" };

        await BridgeProcess.CopyLogAsync(errors, log, limit: 6);

        Assert.Equal(-1, errors.Peek());
        Assert.Equal("one\ntwo\nThe log stops here: it is too long\n", log.ToString());
    }

    private sealed class FullDisk : StringWriter
    {
        public override Task WriteLineAsync(string? value) => throw new IOException("There is not enough space on the disk.");
    }
}
