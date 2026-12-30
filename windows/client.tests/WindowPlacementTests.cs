using BiblePlanner.Client.Placement;
using Xunit;

namespace BiblePlanner.Client.Tests;

public sealed class WindowPlacementTests
{
    private static readonly Screen Main = new(new PixelRect(0, 0, 1920, 1040), 1);
    private static readonly Screen Left = new(new PixelRect(-2560, -300, 2560, 1400), 1);
    private static readonly Screen SharpRight = new(new PixelRect(1920, 0, 2880, 1704), 2);

    [Theory]
    [InlineData(1920, 1040, 1, 370, 120, 1180, 800)]
    [InlineData(2880, 1704, 2, 260, 52, 2360, 1600)]
    [InlineData(1920, 1040, 1.25, 222, 20, 1475, 1000)]
    [InlineData(1000, 700, 1, 0, 0, 1000, 700)]
    [InlineData(1366, 728, 1, 93, 0, 1180, 728)]
    public void Opens_the_first_time_in_the_middle_as_large_as_fits(
        int areaWidth, int areaHeight, double scale, int x, int y, int width, int height)
    {
        var screen = new Screen(new PixelRect(0, 0, areaWidth, areaHeight), scale);

        Assert.Equal(new PixelRect(x, y, width, height), WindowPlacement.Open(null, [screen, Left]));
    }

    [Fact]
    public void Opens_the_first_time_clear_of_a_taskbar_at_the_top_left()
    {
        var screen = new Screen(new PixelRect(60, 40, 1860, 1040), 1);

        Assert.Equal(new PixelRect(400, 160, 1180, 800), WindowPlacement.Open(null, [screen]));
    }

    [Theory]
    [InlineData(100, 50)]
    [InlineData(-2000, -250)]
    [InlineData(-1100, 200)]
    public void Comes_back_where_it_was_on_any_screen(int x, int y) =>
        Assert.Equal(new PixelRect(x, y, 1000, 700), WindowPlacement.Open(Saved(x, y, 1000, 700), [Main, Left]));

    [Fact]
    public void Is_as_large_to_the_eye_on_a_screen_of_another_scale() =>
        Assert.Equal(new PixelRect(2100, 100, 2000, 1400), WindowPlacement.Open(Saved(2100, 100, 1000, 700, 2), [Main, SharpRight]));

    [Theory]
    [InlineData(100)]
    [InlineData(900)]
    [InlineData(928)]
    public void Stays_on_its_screen_beside_one_of_a_larger_scale(int x) =>
        Assert.Equal(new PixelRect(x, 100, 1000, 700), WindowPlacement.Open(Saved(x, 100, 1000, 700), [Main, SharpRight]));

    [Fact]
    public void Opens_whole_on_the_screen_most_of_it_was_on()
    {
        var place = WindowPlacement.Open(Saved(1100, 100, 1000, 700), [Main, SharpRight]);

        AssertWhole(place, Main);
        Assert.Equal((1000, 700), (place.Width, place.Height));
    }

    [Fact]
    public void Goes_to_the_middle_of_the_first_screen_when_its_own_is_gone() =>
        Assert.Equal(new PixelRect(460, 170, 1000, 700), WindowPlacement.Open(Saved(-2000, 100, 1000, 700), [Main, SharpRight]));

    [Fact]
    public void Goes_to_the_middle_too_when_only_its_unseen_edge_was_over_the_screen_that_is_left() =>
        Assert.Equal(new PixelRect(460, 170, 1000, 700), WindowPlacement.Open(Saved(1912, 100, 1000, 700), [Main]));

    [Fact]
    public void Fits_the_first_screen_when_its_own_larger_one_is_gone() =>
        Assert.Equal(Main.WorkArea, WindowPlacement.Open(Saved(-2500, -200, 2400, 1300), [Main]));

    [Theory]
    [InlineData(1, -8, 100)]
    [InlineData(1, 928, 100)]
    [InlineData(1, 300, 348)]
    [InlineData(1.5, -12, 0)]
    [InlineData(1.5, 432, 2)]
    public void Keeps_its_place_against_an_end_of_the_screen(double scale, int x, int y)
    {
        var place = WindowPlacement.Open(Saved(x, y, 1000, 700, scale), [Main with { Scale = scale }]);

        Assert.Equal((x, y), (place.X, place.Y));
        Assert.Equal((1000 * scale, 700 * scale), (place.Width, place.Height));
    }

    [Fact]
    public void Keeps_the_size_of_one_that_fills_the_screen_with_its_unseen_edge() =>
        Assert.Equal(new PixelRect(-8, 0, 1936, 1048), WindowPlacement.Open(Saved(-8, 0, 1936, 1048), [Main]));

    [Fact]
    public void Never_opens_above_the_top() =>
        Assert.Equal(new PixelRect(300, 0, 1000, 700), WindowPlacement.Open(Saved(300, -8, 1000, 700), [Main]));

    [Theory]
    [InlineData(-400, 100)]
    [InlineData(1500, 100)]
    [InlineData(300, 800)]
    [InlineData(1700, 900)]
    public void Is_brought_whole_into_the_screen_at_the_same_size(int x, int y)
    {
        var place = WindowPlacement.Open(Saved(x, y, 1000, 700), [Main]);

        AssertWhole(place, Main);
        Assert.Equal((1000, 700), (place.Width, place.Height));
    }

    [Fact]
    public void Leaves_a_taskbar_that_moved_to_the_top()
    {
        var screen = new Screen(new PixelRect(0, 48, 1920, 1032), 1);

        Assert.Equal(new PixelRect(300, 48, 1000, 700), WindowPlacement.Open(Saved(300, 0, 1000, 700), [screen]));
    }

    [Fact]
    public void Shrinks_with_its_screen()
    {
        var small = new Screen(new PixelRect(0, 0, 1024, 720), 1);

        AssertWhole(WindowPlacement.Open(Saved(200, 100, 1600, 900), [small]), small);
    }

    [Theory]
    [InlineData(1)]
    [InlineData(1.5)]
    public void Is_never_smaller_than_the_least_side(double scale)
    {
        var place = WindowPlacement.Open(Saved(100, 100, 50, 20), [Main with { Scale = scale }]);

        Assert.Equal((480 * scale, 480 * scale), (place.Width, place.Height));
    }

    [Theory]
    [InlineData(true)]
    [InlineData(false)]
    public void Fits_a_screen_smaller_than_the_least_side(bool isFirstTime)
    {
        var tiny = new Screen(new PixelRect(0, 0, 400, 300), 1);

        AssertWhole(WindowPlacement.Open(isFirstTime ? null : Saved(10, 10, 1000, 700), [tiny]), tiny);
    }

    [Theory]
    [InlineData(int.MaxValue, int.MaxValue, 1000, 700)]
    [InlineData(int.MinValue, int.MinValue, 1000, 700)]
    [InlineData(int.MinValue, int.MinValue, 1e300, 1e300)]
    [InlineData(int.MaxValue, 0, double.MaxValue, 700)]
    [InlineData(100, 100, -1000, -700)]
    [InlineData(100, 100, double.PositiveInfinity, double.NegativeInfinity)]
    [InlineData(0, 0, 0, 0)]
    public void Opens_whole_on_a_screen_whatever_the_file_says(int x, int y, double width, double height)
    {
        Screen[] screens = [Main, Left, SharpRight];

        var place = WindowPlacement.Open(Saved(x, y, width, height), screens);

        Assert.Contains(screens, screen => IsWhole(place, screen));
        Assert.True(place.Width >= 480 && place.Height >= 480);
    }

    private static SavedWindow Saved(int x, int y, double width, double height, double scale = 1) =>
        new(x, y, width, height, scale, IsMaximized: false);

    private static void AssertWhole(PixelRect place, Screen screen) => Assert.True(IsWhole(place, screen), $"{place} in {screen}");

    // But for the edge nobody sees, which isn't above it.
    private static bool IsWhole(PixelRect place, Screen screen)
    {
        var (area, edge) = (screen.WorkArea, 8 * screen.Scale);
        return place is { Width: > 0, Height: > 0 }
            && place.X >= area.X - edge && place.Right <= area.Right + edge
            && place.Y >= area.Y && place.Bottom <= area.Bottom + edge;
    }
}
