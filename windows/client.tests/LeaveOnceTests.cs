using Xunit;

namespace BiblePlanner.Client.Tests;

public sealed class LeaveOnceTests
{
    private readonly Clock _clock = new();
    private int _sent;
    private bool _isFailing;
    private readonly LeaveOnce _leave;

    public LeaveOnceTests() => _leave = new LeaveOnce(
        _ =>
        {
            if (_isFailing) throw new IOException("gone");
            _sent++;
            return Task.CompletedTask;
        },
        new { type = "back" },
        _clock);

    [Fact]
    public async Task Ignores_a_second_way_back_while_the_page_leaves()
    {
        await _leave.LeaveAsync();
        _clock.Advance(TimeSpan.FromMilliseconds(300));
        await _leave.LeaveAsync();

        Assert.Equal(1, _sent);
    }

    [Fact]
    public async Task Leaves_again_a_page_that_is_still_there()
    {
        await _leave.LeaveAsync();
        _clock.Advance(TimeSpan.FromSeconds(2));
        await _leave.LeaveAsync();

        Assert.Equal(2, _sent);
    }

    [Fact]
    public async Task Leaves_again_after_a_way_back_that_failed()
    {
        _isFailing = true;
        await Assert.ThrowsAsync<IOException>(_leave.LeaveAsync);
        _isFailing = false;

        await _leave.LeaveAsync();

        Assert.Equal(1, _sent);
    }

    private sealed class Clock : TimeProvider
    {
        private long _ticks;

        public override long TimestampFrequency => TimeSpan.TicksPerSecond;

        public override long GetTimestamp() => _ticks;

        public void Advance(TimeSpan time) => _ticks += time.Ticks;
    }
}
