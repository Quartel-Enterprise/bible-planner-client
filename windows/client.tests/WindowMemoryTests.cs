using BiblePlanner.Client.Placement;
using Xunit;

namespace BiblePlanner.Client.Tests;

public sealed class WindowMemoryTests : IDisposable
{
    private static readonly PixelRect Place = new(100, 50, 1000, 700);
    private static readonly PixelRect MaximizedPlace = new(-8, -8, 1936, 1056);
    private static readonly SavedWindow Left = new(100, 50, 1000, 700, 1, IsMaximized: false);
    private readonly string _appData = Directory.CreateTempSubdirectory("bible-planner-tests").FullName;
    private readonly string _folder;
    private readonly string _file;

    public WindowMemoryTests()
    {
        _folder = Path.Combine(_appData, "com.quare.bibleplanner");
        _file = Path.Combine(_folder, "window.json");
    }

    public void Dispose() => Directory.Delete(_appData, recursive: true);

    [Theory]
    [InlineData(null)]
    [InlineData("")]
    public void Has_nowhere_to_remember_without_the_folder_of_the_apps(string? appData) => Assert.Null(WindowMemory.In(appData));

    [Fact]
    public void Remembers_nothing_the_first_time()
    {
        var memory = Open();

        Assert.Null(memory.Load());
        memory.Save();
        Assert.False(Directory.Exists(_folder));
    }

    [Fact]
    public void Remembers_the_window_in_the_next_run()
    {
        var memory = Open();
        memory.Observe(WindowState.Restored, new PixelRect(-1500, -200, 1500, 1050), 1.5);
        memory.Save();

        Assert.True(File.Exists(_file));
        Assert.Equal(new SavedWindow(-1500, -200, 1000, 700, 1.5, IsMaximized: false), Open().Load());
    }

    [Theory]
    [InlineData("")]
    [InlineData("null")]
    [InlineData("{\"x\":")]
    [InlineData("[]")]
    [InlineData("not json")]
    [InlineData("{\"x\":99999999999,\"y\":0,\"width\":1000,\"height\":700,\"scale\":1,\"isMaximized\":false}")]
    public void Takes_a_file_it_cannot_read_as_none(string text)
    {
        Write(text);
        var memory = Open();

        Assert.Null(memory.Load());
        memory.Observe(WindowState.Restored, Place, 1);
        memory.Save();
        Assert.Equal(Left, Open().Load());
    }

    [Fact]
    public void Opens_from_a_size_no_number_can_hold()
    {
        Write("{\"x\":0,\"y\":0,\"width\":1e400,\"height\":-1e400,\"scale\":1,\"isMaximized\":false}");
        var screen = new Screen(new PixelRect(0, 0, 1920, 1040), 1);

        var saved = Open().Load();
        Assert.NotNull(saved);

        var place = WindowPlacement.Open(saved, [screen]);

        Assert.InRange(place.Width, 480, 1936);
        Assert.InRange(place.Height, 480, 1048);
    }

    [Fact]
    public void Remembers_a_maximized_window_with_the_place_it_goes_back_to()
    {
        var memory = Open();
        memory.Observe(WindowState.Restored, Place, 1);
        memory.Observe(WindowState.Maximized, MaximizedPlace, 1);
        memory.Save();

        Assert.Equal(Left with { IsMaximized = true }, Open().Load());
    }

    [Fact]
    public void Forgets_it_was_maximized_once_restored()
    {
        var memory = Open();
        memory.Observe(WindowState.Restored, Place, 1);
        memory.Observe(WindowState.Maximized, MaximizedPlace, 1);
        memory.Observe(WindowState.Restored, Place, 1);

        Assert.Equal(Left, memory.Window);
    }

    [Fact]
    public void Follows_a_window_that_would_reach_the_other_screen_at_its_scale()
    {
        var memory = Open();
        memory.Observe(WindowState.Restored, new PixelRect(910, 100, 1000, 700), 1);
        memory.Observe(WindowState.Maximized, new PixelRect(1904, -16, 2912, 1736), 2);

        Assert.Equal(new SavedWindow(2360, 152, 1000, 700, 2, IsMaximized: true), memory.Window);
    }

    [Fact]
    public void Goes_back_to_the_screen_it_was_maximized_on()
    {
        var other = new Screen(new PixelRect(1920, 0, 2880, 1704), 2);
        var memory = Open();
        memory.Observe(WindowState.Restored, Place, 1);
        memory.Observe(WindowState.Maximized, MaximizedPlace, 1);
        memory.Observe(WindowState.Maximized, new PixelRect(1904, -16, 2912, 1736), 2);

        Assert.Equal(new SavedWindow(2360, 152, 1000, 700, 2, IsMaximized: true), memory.Window);
        Assert.Equal(
            new PixelRect(2360, 152, 2000, 1400),
            WindowPlacement.Open(memory.Window, [new Screen(new PixelRect(0, 0, 1920, 1040), 1), other]));
    }

    [Theory]
    [InlineData(WindowState.Minimized, false)]
    [InlineData(WindowState.Minimized, true)]
    [InlineData(WindowState.FullScreen, false)]
    [InlineData(WindowState.FullScreen, true)]
    public void Remembers_it_as_it_was_before_being_out_of_the_way(WindowState state, bool isMaximized)
    {
        var memory = Open();
        memory.Observe(WindowState.Restored, Place, 1);
        if (isMaximized) memory.Observe(WindowState.Maximized, MaximizedPlace, 1);
        memory.Observe(state, new PixelRect(-32000, -32000, 160, 28), 1);

        Assert.Equal(Left with { IsMaximized = isMaximized }, memory.Window);
    }

    [Theory]
    [InlineData(WindowState.Minimized)]
    [InlineData(WindowState.FullScreen)]
    [InlineData(WindowState.Maximized)]
    public void Has_nothing_to_remember_before_it_knows_a_place_to_go_back_to(WindowState state)
    {
        var memory = Open();
        memory.Observe(state, MaximizedPlace, 1);

        Assert.Null(memory.Window);
    }

    [Theory]
    [InlineData(0)]
    [InlineData(-1)]
    [InlineData(double.NaN)]
    [InlineData(double.PositiveInfinity)]
    public void Keeps_what_it_had_when_the_scale_is_unknown(double scale)
    {
        var memory = Open();
        memory.Observe(WindowState.Restored, Place, 1);
        memory.Observe(WindowState.Restored, Place with { X = 300 }, scale);
        memory.Observe(WindowState.Maximized, MaximizedPlace, scale);
        memory.Save();

        Assert.Equal(Left, Open().Load());
    }

    [Fact]
    public void Writes_only_what_changed()
    {
        var memory = Open();
        memory.Observe(WindowState.Restored, Place, 1);
        memory.Save();
        File.Delete(_file);

        memory.Observe(WindowState.Restored, Place, 1);
        memory.Save();
        Assert.False(File.Exists(_file));

        memory.Observe(WindowState.Restored, Place with { X = 101 }, 1);
        memory.Save();
        Assert.True(File.Exists(_file));
    }

    [Fact]
    public void Does_not_write_again_what_it_read()
    {
        var first = Open();
        first.Observe(WindowState.Restored, Place, 1);
        first.Save();
        var memory = Open();
        memory.Load();
        File.Delete(_file);

        memory.Observe(WindowState.Restored, Place, 1);
        memory.Save();

        Assert.False(File.Exists(_file));
    }

    [Fact]
    public void Goes_on_when_the_file_cannot_be_written_and_writes_it_later()
    {
        Directory.CreateDirectory(_file);
        var memory = Open();
        Assert.Null(memory.Load());
        memory.Observe(WindowState.Restored, Place, 1);

        memory.Save();
        Directory.Delete(_file);
        memory.Save();

        Assert.Equal(Left, Open().Load());
    }

    [Theory]
    [InlineData(1)]
    [InlineData(1.25)]
    [InlineData(1.5)]
    [InlineData(1.75)]
    public void Keeps_every_size_through_many_runs(double scale)
    {
        var screen = new Screen(new PixelRect(0, 0, 3840, 2100), scale);
        for (var side = 900; side < 910; side++)
        {
            var first = new PixelRect(101, 53, side, side + 1);
            var place = first;
            for (var run = 0; run < 5; run++)
            {
                var memory = Open();
                memory.Observe(WindowState.Restored, place, scale);
                memory.Save();
                place = WindowPlacement.Open(Open().Load(), [screen]);
            }

            Assert.Equal(first, place);
        }
    }

    private WindowMemory Open() => WindowMemory.In(_appData)!;

    private void Write(string text)
    {
        Directory.CreateDirectory(_folder);
        File.WriteAllText(_file, text);
    }
}
