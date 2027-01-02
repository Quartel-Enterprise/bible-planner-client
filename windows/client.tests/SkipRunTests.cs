using Xunit;

namespace BiblePlanner.Client.Tests;

public sealed class SkipRunTests
{
    private readonly SkipRun _run = new();

    [Theory]
    [InlineData(new[] { 5 }, "+5")]
    [InlineData(new[] { -10, -10 }, "-20")]
    [InlineData(new[] { 5, 10 }, "+15")]
    [InlineData(new[] { 10, 10, -5 }, "-5")]
    [InlineData(new[] { -5, 10 }, "+10")]
    public void Adds_up_the_skips_to_one_side(int[] skips, string text)
    {
        foreach (var seconds in skips) _run.Add(seconds);

        Assert.Equal(text, _run.Text);
    }

    [Fact]
    public void Starts_over_once_they_stop()
    {
        _run.Add(10);
        _run.End();
        _run.Add(10);

        Assert.Equal("+10", _run.Text);
    }

    [Theory]
    [InlineData(0, 0)]
    [InlineData(0.5, 80)]
    [InlineData(1, 160)]
    public void Stands_over_the_thumb_and_whole_at_both_ends(double fraction, double left) =>
        Assert.Equal(left, SkipRun.LeftOf(fraction, barWidth: 200, thumbWidth: 20, width: 40));
}
