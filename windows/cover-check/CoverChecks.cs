using System.Runtime.InteropServices;
using BiblePlanner.App.Covers;
using BiblePlanner.Client.Bridge;
using BiblePlanner.Client.Covers;
using Microsoft.UI;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Media;
using Microsoft.UI.Xaml.Shapes;
using Windows.Graphics;
using WinRT.Interop;

namespace BiblePlanner.CoverCheck;

/// <summary>Goes through what a cover has to show, and looks for it in the window.</summary>
internal sealed partial class CoverChecks(string folder)
{
    private const uint SetAnimations = 0x1043;
    private static readonly TimeSpan Longest = TimeSpan.FromSeconds(10);
    private static readonly Rgb NoCover = new(255, 0, 255);

    private readonly FakeBridge _process = new();
    private readonly CoverFrame _page = new() { Background = new SolidColorBrush(Colors.White) };
    private readonly Window _window = new();
    private int _step;
    private bool _hasFailed;

    public async Task<bool> RunAsync()
    {
        // A server comes with them off.
        SetSystemAnimations(true);
        var queue = _page.DispatcherQueue;
        _page.Covers.Bridge = new BridgeClient(_process, action => queue.TryEnqueue(() => action()));
        _ = _page.Covers.Bridge.StartAsync();
        _window.Content = _page;
        _window.AppWindow.ResizeClient(new SizeInt32(Drawing.Width, Drawing.Height));
        _window.Activate();

        await CheckOneAsync();
        await CheckManyAsync();
        await CheckFoldAsync();
        await CheckSeriesAsync();
        return !_hasFailed;
    }

    private async Task CheckOneAsync()
    {
        var cover = new CoverView
        {
            Book = "RUT",
            Rounding = 0,
            VerticalAlignment = VerticalAlignment.Top,
            Fallback = new Rectangle { Fill = new SolidColorBrush(Colors.Magenta) },
        };
        _page.Children.Add(cover);

        await ExpectAsync("A book nobody started is grey", picture =>
            GroundAt(picture, Drawing.TopRow).IsLike(Drawing.Ground.Grey) && GroundAt(picture, Drawing.BottomRow).IsLike(Drawing.Ground.Grey));
        cover.ReadShare = 0.5;
        await ExpectAsync("Half read, its lower half has its colors", picture =>
            GroundAt(picture, Drawing.TopRow).IsLike(Drawing.Ground.Grey) && GroundAt(picture, Drawing.BottomRow).IsLike(Drawing.Ground));
        cover.ReadShare = 1;
        await ExpectAsync("All read, all of it has them and nothing of the finale", picture =>
            GroundAt(picture, Drawing.TopRow).IsLike(Drawing.Ground) && IsBeforeFinale(picture));
        cover.IsFinaleVisible = true;
        await ExpectAsync("After the finale, it shows what the finale brought", IsAfterFinale);

        (cover.IsFinaleVisible, cover.ReadShare) = (false, 0.5);
        await ExpectAsync("It goes back when a chapter is unmarked", picture =>
            GroundAt(picture, Drawing.TopRow).IsLike(Drawing.Ground.Grey) && IsBeforeFinale(picture));
        await ExpectStillAsync("Nothing moves until the page allows it");
        _page.Covers.CanMove = true;
        await ExpectAsync("It moves", picture => BarAt(picture, Drawing.BottomRow) > 100);
        var moving = WindowPicture.Take(Handle);
        var (above, below) = (BarAt(moving, Drawing.TopRow), BarAt(moving, Drawing.BottomRow));
        Tell("The grey and the colored copies show the same picture", Math.Abs(above - below) <= 2, moving, $"{above} and {below}");
        SetSystemAnimations(false);
        await Task.Delay(500);
        await ExpectStillAsync("Nothing moves with Windows' animations off");
        SetSystemAnimations(true);
        await Task.Delay(500);
        await ExpectMovingAsync("It moves again with them on");

        // As marking the last chapter does.
        var ends = 0;
        cover.FinaleEnded += () => ends++;
        bool HasFinale(WindowPicture picture) => IsLike(picture, Drawing.FinalePlace, Drawing.Finale);
        cover.ReadShare = 1;
        await Task.Delay(100);
        cover.IsFinalePlaying = true;
        await Task.Delay(100);
        var rising = WindowPicture.Take(Handle);
        Tell("The grey copy stays under the colors while they rise", GroundAt(rising, 10).IsLike(Drawing.Ground.Grey), rising);
        await ExpectAsync("The colors reach the top before the finale", picture =>
            GroundAt(picture, Drawing.TopRow).IsLike(Drawing.Ground) && !HasFinale(picture));
        await ExpectAsync("The finale plays", HasFinale);
        Tell("The finale goes on after it starts", ends == 0, WindowPicture.Take(Handle));
        await ExpectAsync("The finale ends", _ => ends == 1);
        await ExpectAsync("It stays as finished", IsAfterFinale);
        await ExpectMovingAsync("And goes on moving");
        cover.IsFinaleVisible = true;
        cover.IsFinalePlaying = false;
        await Task.Delay(500);
        cover.IsFinalePlaying = true;
        // The finale's block is there from its first picture, and the form only gets to its place near the last one.
        await ExpectAsync("Asked again, it plays from its start", picture => HasFinale(picture) && !IsAfterFinale(picture));
        await ExpectAsync("And ends again", picture => ends == 2 && IsAfterFinale(picture));
        cover.IsFinalePlaying = false;
        await Task.Delay(100);
        cover.IsFinalePlaying = true;
        await Task.Delay(1000);
        cover.IsFinalePlaying = false;
        // Longer than what is left of it, after which it would stand still.
        await Task.Delay(5000);
        await ExpectMovingAsync("Cut short while it plays again, it goes on as finished");

        (cover.IsFinalePlaying, cover.IsFinaleVisible, cover.ReadShare) = (false, false, 0.5);
        await ExpectAsync("Unmarking a chapter hides what the finale brought", picture =>
            GroundAt(picture, Drawing.TopRow).IsLike(Drawing.Ground.Grey) && IsBeforeFinale(picture));
        cover.ReadShare = 1;
        cover.IsPaused = true;
        cover.IsFinalePlaying = true;
        await Task.Delay(5000);
        var paused = WindowPicture.Take(Handle);
        Tell("Paused, the finale waits", ends == 2 && !HasFinale(paused), paused);
        cover.IsPaused = false;
        await ExpectAsync("And plays once it isn't", HasFinale);
        cover.IsFinalePlaying = false;
        await ExpectAsync("No longer asked for, it goes to its last picture", IsAfterFinale);
        Tell("Which isn't having ended", ends == 2, WindowPicture.Take(Handle));

        cover.ReadShare = 0.5;
        cover.ReadShare = 1;
        cover.IsFinalePlaying = true;
        await ExpectAsync("Another finale plays", HasFinale);
        _page.Covers.CanMove = false;
        await ExpectAsync("Turning the animations off ends it in its last picture", picture => ends == 3 && IsAfterFinale(picture));
        await ExpectStillAsync("And nothing moves");

        (cover.IsFinalePlaying, cover.ReadShare) = (false, 0.5);
        await ExpectAsync("It starts over with a chapter unmarked", IsBeforeFinale);
        (cover.ReadShare, cover.IsFinalePlaying) = (1, true);
        await ExpectAsync("Where nothing moves, a finale is its last picture at once", picture => ends == 4 && IsAfterFinale(picture));

        (cover.IsFinalePlaying, cover.ReadShare) = (false, 0.5);
        cover.Book = FakeBridge.BookWithoutCover;
        await ExpectAsync("Without a cover, it shows what the page has for it", picture => picture[200, 300].IsLike(NoCover));
        (cover.ReadShare, cover.IsFinalePlaying) = (1, true);
        await Task.Delay(500);
        Tell("Without a cover, no finale ends", ends == 4, WindowPicture.Take(Handle));
        Tell("And none failed, since its files may still come", !cover.HasFailed, WindowPicture.Take(Handle));
        cover.Book = FakeBridge.BookWithBrokenCover;
        await ExpectAsync("Files that can't be drawn show what the page has for no cover, and say that they failed", picture =>
            cover.HasFailed && cover.IsAvailable == false && picture[200, 300].IsLike(NoCover));
        await Task.Delay(500);
        Tell("And no finale ends", ends == 4, WindowPicture.Take(Handle));
        cover.Book = "RUT";
        await ExpectAsync("A cover that can be drawn takes its place, and its finale ends", picture =>
            !cover.HasFailed && ends == 5 && IsAfterFinale(picture));
        _page.Children.Clear();
        await ExpectScreensAsync("It lets its screen go as it leaves", count => count == 0);
    }

    private async Task CheckManyAsync()
    {
        const int count = 40;
        // In cells that are used again, as the list of books has them.
        var list = new ItemsRepeater
        {
            Width = 200,
            ItemsSource = Enumerable.Range(0, count).ToArray(),
            ItemTemplate = new CoverFactory(),
            Layout = new UniformGridLayout { MinItemWidth = 200 },
        };
        var scroller = new ScrollViewer { Content = list };
        _page.Children.Add(scroller);

        await ExpectAsync("The first cover of a list is drawn", picture => picture[180, 280].IsLike(Drawing.Ground));
        await ExpectScreensAsync("Only the covers near the screen have files", open => open is >= 2 and <= 5);
        var closed = _process.ClosedScreens;
        scroller.ChangeView(null, 300 * count, null, disableAnimation: true);
        await ExpectAsync("The covers that come into view are drawn", picture => picture[180, 580].IsLike(Drawing.Ground));
        await ExpectScreensAsync("The ones left behind let theirs go", open => open is >= 2 and <= 5 && _process.ClosedScreens > closed);
        _page.Visibility = Visibility.Collapsed;
        _page.Visibility = Visibility.Visible;
        await ExpectAsync("They are there when the page is back", picture => picture[180, 580].IsLike(Drawing.Ground));
    }

    // As the top of a book's page has it.
    private async Task CheckFoldAsync()
    {
        const int full = Drawing.Width * 3 / 4;
        const int bar = 56;
        const int thumbLeft = 62;
        // On the ground of the drawing, left of its bar, and inside the thumbnail.
        const int left = 20;
        const int inThumb = 90;
        var text = new Rgb(120, 200, 120);
        var ground = new Rgb(40, 40, 40);
        _page.Children.Clear();
        _page.Covers.CanMove = false;
        var scroller = new ScrollViewer
        {
            Content = new Border { Padding = new Thickness(0, full, 0, 0), Child = new Rectangle { Height = 2000, Fill = BrushOf(text) } },
        };
        var cover = new CoverView { Book = "RUT", Kind = CoverKind.BOOK_HEADER, ReadShare = 0.5, Rounding = 0 };
        var check = new Border { Width = 34, Height = 34, HorizontalAlignment = HorizontalAlignment.Right, VerticalAlignment = VerticalAlignment.Bottom };
        var place = new Grid
        {
            Width = Drawing.Width,
            Height = full,
            HorizontalAlignment = HorizontalAlignment.Left,
            VerticalAlignment = VerticalAlignment.Top,
            Children = { cover, check },
        };
        var barGround = new Border { Height = bar, VerticalAlignment = VerticalAlignment.Top, Background = BrushOf(ground) };
        foreach (var part in new UIElement[] { scroller, barGround, place }) _page.Children.Add(part);
        var fold = new CoverFold(scroller, place, cover, check, barGround);
        fold.Spread(Drawing.Width, bar, thumbLeft);

        async Task ScrollAsync(double offset, bool isAnimated = false)
        {
            scroller.ChangeView(null, offset, null, disableAnimation: true);
            await Task.Delay(200);
            fold.Follow(scroller.VerticalOffset, isAnimated);
        }

        await ExpectAsync("The wide cover is whole at the top, its lower half in color", picture =>
            picture[left, 10].IsLike(Drawing.Sky.Grey) && picture[left, 140].IsLike(Drawing.Ground.Grey)
            && picture[left, 160].IsLike(Drawing.Ground) && picture[left, full - 5].IsLike(Drawing.Ground) && picture[left, full + 5].IsLike(text));
        Tell("It says there is such a cover", cover.IsAvailable == true, WindowPicture.Take(Handle));
        bool IsCut(WindowPicture picture) =>
            picture[left, 10].IsLike(Drawing.Ground.Grey) && picture[left, 90].IsLike(Drawing.Ground.Grey)
            && picture[left, 110].IsLike(Drawing.Ground) && picture[left, 195].IsLike(Drawing.Ground) && picture[left, 205].IsLike(text);
        await ScrollAsync(100);
        await ExpectAsync("Scrolled, it is cut from above and half of what is left has its colors", IsCut);
        await ScrollAsync(200, isAnimated: true);
        bool IsThumb(WindowPicture picture) =>
            picture[inThumb, 14].IsLike(Drawing.Ground.Grey) && picture[inThumb, 42].IsLike(Drawing.Ground)
            && picture[left, 28].IsLike(ground) && picture[thumbLeft + 70, 28].IsLike(ground) && picture[inThumb, 50].IsLike(ground)
            && picture[thumbLeft, 10].IsLike(ground);
        await ExpectAsync("Further, it folds into a round thumbnail in the bar, in color up to the same share", IsThumb);
        await ScrollAsync(170, isAnimated: true);
        await Task.Delay(500);
        Tell("A little back, it stays folded", IsThumb(WindowPicture.Take(Handle)), WindowPicture.Take(Handle));
        await ScrollAsync(100, isAnimated: true);
        await ExpectAsync("Further back, it unfolds", IsCut);

        _page.Covers.CanMove = true;
        const int row = 180;
        await ExpectMovingAsync("The wide cover moves", row);
        cover.IsPaused = true;
        await ExpectStillAsync("Paused, it stops", row);
        cover.ReadShare = 1;
        await ExpectAsync("And still takes its colors", picture => picture[left, 5].IsLike(Drawing.Ground));
        cover.IsPaused = false;
        await ExpectMovingAsync("It goes on from there", row);

        cover.ReadShare = 0.5;
        (place.Width, place.Height) = (320, 180);
        place.Margin = new Thickness(24, 24, 0, 0);
        fold.Ride();
        await ScrollAsync(0);
        await ExpectAsync("As a card it is cut to 16:9, half of it in color", picture =>
            picture[40, 30].IsLike(Drawing.Ground.Grey) && picture[40, 110].IsLike(Drawing.Ground.Grey)
            && picture[40, 118].IsLike(Drawing.Ground) && picture[40, 200].IsLike(Drawing.Ground) && !picture[40, 208].IsLike(Drawing.Ground));
        await ScrollAsync(100);
        await ExpectAsync("It goes up with the page, as large", picture =>
            picture[40, 10].IsLike(Drawing.Ground.Grey) && picture[40, 100].IsLike(Drawing.Ground) && !picture[40, 108].IsLike(Drawing.Ground));

        cover.DistanceFromView = 1000;
        await ExpectScreensAsync("Far from the view it lets its files go", open => open == 0);
        cover.DistanceFromView = 0;
        await ExpectAsync("They are there when it is back", picture => picture[40, 100].IsLike(Drawing.Ground));

        cover.Book = FakeBridge.BookWithoutCover;
        await ExpectAsync("It says when there is no such cover", _ => cover.IsAvailable == false);
    }

    // Over the picture of the series, as the episodes' pages have it.
    private async Task CheckSeriesAsync()
    {
        // The whole of it, 225 high, from edge to edge.
        const int row = 200;
        var still = new Rgb(120, 200, 120);
        _page.Children.Clear();
        _page.Covers.CanMove = false;
        var cover = new CoverView { Book = "RUT", Kind = CoverKind.SERIES };
        _page.Children.Add(new Grid
        {
            Height = Drawing.Width * 9 / 16,
            VerticalAlignment = VerticalAlignment.Top,
            Children = { new Rectangle { Fill = BrushOf(still) }, cover },
        });
        bool IsStill(WindowPicture picture) =>
            _process.OpenScreens == 0 && new[] { 20, 200, 380 }.All(x => picture[x, 10].IsLike(still) && picture[x, 215].IsLike(still));
        bool IsWhole(WindowPicture picture) =>
            picture[20, 10].IsLike(Drawing.Ground) && picture[380, 10].IsLike(Drawing.Ground) && picture[20, 215].IsLike(Drawing.Ground);
        var opened = _process.OpenedScreens;

        await Task.Delay(1000);
        var before = WindowPicture.Take(Handle);
        Tell("Where nothing moves, a series asks for no files and leaves its picture", IsStill(before) && _process.OpenedScreens == opened, before);
        _page.Covers.CanMove = true;
        await ExpectAsync("It takes the picture's place, all in color, with nothing read", IsWhole);
        await ExpectMovingAsync("It moves", row);
        // Near the end of its file, which a loop as long as a book's would never get to.
        await ExpectAsync("Its form changes through its keyframes, up to the end of the file", picture =>
            IsLike(picture, Drawing.SeriesTrianglePlace, Drawing.FirstForm)
            && IsLike(picture, Drawing.SeriesNoCornerPlace, Drawing.Ground)
            && IsLike(picture, Drawing.SeriesBlockPlace, Drawing.Ground));
        await ExpectAsync("And is back as it starts over", picture =>
            IsLike(picture, Drawing.SeriesBlockPlace, Drawing.FirstForm) && !IsLike(picture, Drawing.SeriesTrianglePlace, Drawing.FirstForm));
        await ExpectMovingAsync("It goes on after its end", row);
        (cover.IsFinaleVisible, cover.IsFinalePlaying) = (true, true);
        await Task.Delay(500);
        await ExpectMovingAsync("It has no finale to stop for", row);

        SetSystemAnimations(false);
        await ExpectAsync("With Windows' animations off it gives its picture back and lets its files go", IsStill);
        SetSystemAnimations(true);
        await ExpectAsync("With them on again it is back", IsWhole);
        cover.Book = FakeBridge.BookWithoutCover;
        await ExpectAsync("Without a cover its picture stays, once it says there is none", picture =>
            cover.IsAvailable == false && picture[20, 10].IsLike(still) && picture[380, 215].IsLike(still));
    }

    private static bool IsLike(WindowPicture picture, (int X, int Y) place, Rgb color) => picture[place.X, place.Y].IsLike(color);

    private static SolidColorBrush BrushOf(Rgb color) => new(ColorHelper.FromArgb(255, (byte)color.R, (byte)color.G, (byte)color.B));

    private nint Handle => WindowNative.GetWindowHandle(_window);

    private static bool IsBeforeFinale(WindowPicture picture) =>
        !IsLike(picture, Drawing.FinalePlace, Drawing.Finale)
        && IsLike(picture, Drawing.FirstFormPlace, Drawing.FirstForm)
        && !IsLike(picture, Drawing.FinishedFormPlace, Drawing.FinishedForm);

    // The form is in its other place and its other color, which it only gets to through its keyframes.
    private static bool IsAfterFinale(WindowPicture picture) =>
        IsLike(picture, Drawing.FinalePlace, Drawing.Finale)
        && IsLike(picture, Drawing.FinishedFormPlace, Drawing.FinishedForm)
        && !IsLike(picture, Drawing.FirstFormPlace, Drawing.FirstForm);

    // Left of where the bar goes.
    private static Rgb GroundAt(WindowPicture picture, int row) => picture[20, row];

    // Where the bar is in a row, or -1: the only thing in it that isn't the ground.
    private static int BarAt(WindowPicture picture, int row)
    {
        for (var x = 0; x < Drawing.Width; x++)
        {
            if (picture[x, row].IsLike(Drawing.Bar)) return x;
        }
        return -1;
    }

    // Until it is somewhere else, since the bar also comes back to where it was.
    private async Task ExpectMovingAsync(string what, int row = Drawing.BottomRow)
    {
        var from = BarAt(WindowPicture.Take(Handle), row);
        await ExpectAsync(what, picture => from >= 0 && BarAt(picture, row) is >= 0 and var to && to != from);
    }

    private async Task ExpectStillAsync(string what, int row = Drawing.BottomRow)
    {
        var before = WindowPicture.Take(Handle);
        await Task.Delay(1500);
        var after = WindowPicture.Take(Handle);
        var (from, to) = (BarAt(before, row), BarAt(after, row));
        Tell(what, from >= 0 && from == to, after, $"{from}, then {to}");
    }

    private async Task ExpectAsync(string what, Func<WindowPicture, bool> isThere)
    {
        var end = DateTime.UtcNow + Longest;
        while (true)
        {
            await Task.Delay(100);
            var picture = WindowPicture.Take(Handle);
            var isDone = isThere(picture);
            if (!isDone && DateTime.UtcNow < end) continue;
            Tell(what, isDone, picture);
            return;
        }
    }

    private async Task ExpectScreensAsync(string what, Func<int, bool> isRight)
    {
        var end = DateTime.UtcNow + Longest;
        while (!isRight(_process.OpenScreens) && DateTime.UtcNow < end) await Task.Delay(100);
        Tell(what, isRight(_process.OpenScreens), WindowPicture.Take(Handle), $"{_process.OpenScreens} open");
    }

    private void Tell(string what, bool isRight, WindowPicture picture, string details = "")
    {
        _hasFailed |= !isRight;
        picture.Save(System.IO.Path.Combine(folder, $"{++_step:00}.bmp"));
        Console.WriteLine($"{(isRight ? "ok    " : "FAILED")} {_step:00} {what}{(details == "" ? "" : $" ({details})")}");
    }

    private static void SetSystemAnimations(bool isOn)
    {
        // Kept for the person and told to every window, as Windows' own settings do.
        if (!SystemParametersInfo(SetAnimations, 0, isOn ? 1 : 0, 3)) throw new InvalidOperationException("Windows kept its animations as they were");
    }

    [LibraryImport("user32.dll", EntryPoint = "SystemParametersInfoW", SetLastError = true)]
    [return: MarshalAs(UnmanagedType.Bool)]
    private static partial bool SystemParametersInfo(uint action, uint parameter, nint value, uint flags);
}
