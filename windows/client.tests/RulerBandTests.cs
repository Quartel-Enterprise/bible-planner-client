using BiblePlanner.Client.Reader;
using Xunit;

namespace BiblePlanner.Client.Tests;

public sealed class RulerBandTests
{
    private readonly RulerBand _band = new();

    public RulerBandTests() => _band.Measure(lines: 2, lineHeight: 30, textHeight: 500, reserved: 80);

    [Fact]
    public void Starts_near_the_top_with_room_around_its_lines() => Assert.Equal((24, 74), (_band.Top, _band.Height));

    [Theory]
    [InlineData(200, 163)]
    [InlineData(0, 0)]
    [InlineData(415, 346)]
    [InlineData(450, 24)]
    public void Goes_under_the_pointer_but_not_to_its_buttons(double pointer, double top)
    {
        _band.Follow(pointer);

        Assert.Equal(top, _band.Top);
    }

    [Fact]
    public void Leaves_nothing_to_come_back_from_past_an_end()
    {
        _band.Move(-500);
        Assert.Equal(0, _band.Top);
        _band.Move(10);
        Assert.Equal(10, _band.Top);
        _band.Move(5000);
        _band.Move(-6);

        Assert.Equal(340, _band.Top);
    }

    [Fact]
    public void Stays_in_a_window_smaller_than_itself()
    {
        _band.Measure(lines: 4, lineHeight: 30, textHeight: 100, reserved: 80);

        Assert.Equal(0, _band.Top);
    }

    [Fact]
    public void Starts_over_when_turned_on_again()
    {
        _band.Follow(200);
        _band.Reset();

        Assert.Equal(24, _band.Top);
    }
}
