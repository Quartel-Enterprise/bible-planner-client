using System.Text.Json;

namespace BiblePlanner.CoverCheck;

/// <summary>
/// An invented cover, with a little of all the real ones have: a colored ground, a bar that crosses it while it moves, a
/// shape that changes its form and its color between the first picture and the finished one, and a block that only the
/// finale brings. Its layers are numbered from the back, as theirs are.
/// </summary>
internal static class Drawing
{
    public const int Width = 400;
    public const int Height = 600;

    public static readonly Rgb Ground = new(32, 96, 192);
    public static readonly Rgb Bar = new(240, 240, 240);
    public static readonly Rgb FirstForm = new(32, 160, 64);
    public static readonly Rgb FinishedForm = new(208, 32, 32);
    public static readonly Rgb Finale = new(248, 208, 32);

    /// <summary>In the middle of the form before and after the finale, and of the finale's block.</summary>
    public static readonly (int X, int Y) FirstFormPlace = (50, 520);
    public static readonly (int X, int Y) FinishedFormPlace = (350, 520);
    public static readonly (int X, int Y) FinalePlace = (350, 60);

    /// <summary>The rows with only the ground and the bar, one near the top and one near the bottom.</summary>
    public const int TopRow = 200;
    public const int BottomRow = 440;

    /// <summary>The wide cover: over the ground, a sky in the top quarter, which is what goes when it is cut.</summary>
    public static readonly Rgb Sky = new(224, 128, 32);

    /// <summary>
    /// In the series' block, and in the triangle it becomes and in the corner the block would have beside it. In the window's
    /// pixels, where its drawing, 640 wide, shows <see cref="Width"/> wide.
    /// </summary>
    public static readonly (int X, int Y) SeriesBlockPlace = (55, 65);
    public static readonly (int X, int Y) SeriesTrianglePlace = (325, 85);
    public static readonly (int X, int Y) SeriesNoCornerPlace = (368, 45);

    private const int BookFrames = 600;
    private const int SeriesFrames = 240;

    public static string Create(bool isGrey)
    {
        double[] Color(Rgb color) => ColorOf(color, isGrey);
        // Its form and its color, between the start of the finale and near its end.
        var form = new object[]
        {
            new { ty = "sh", ks = Moving((240, new[] { Square(10, 480, 80) }), (330, new[] { Square(300, 470, 100) })) },
            Fill(Moving((240, Color(FirstForm)), (330, Color(FinishedForm)))),
        };
        // Across and back in every segment, from the same place.
        var crossing = Moving(
            [.. new[] { (0, 40), (120, 320), (240, 40), (300, 320), (360, 40), (480, 320), (600, 40) }
                .Select(stop => (stop.Item1, (object)new[] { stop.Item2, 0, 0 }))]);
        var mask = new { inv = false, mode = "a", pt = Still(Square(300, 10, 100)), o = Still(100), x = Still(0) };
        var origin = Still(new[] { 0, 0, 0 });
        return Write(
            Width,
            Height,
            BookFrames,
            Layer(4, 240, origin, [Box(250, 0, 150, 150), Fill(Still(Color(Finale)))], mask),
            Layer(3, 0, origin, form),
            Layer(2, 0, crossing, [Box(0, 150, 20, 320), Fill(Still(Color(Bar)))]),
            Layer(1, 0, origin, [Box(0, 0, Width, Height), Fill(Still(Color(Ground)))]));
    }

    public static string CreateWide(bool isGrey)
    {
        const int width = 640;
        const int height = 480;
        object Fill(Rgb color) => Drawing.Fill(Still(ColorOf(color, isGrey)));
        var origin = Still(new[] { 0, 0, 0 });
        var crossing = Moving((0, new[] { 480, 0, 0 }), (120, new[] { 600, 0, 0 }), (240, new[] { 480, 0, 0 }));
        return Write(
            width,
            height,
            BookFrames,
            Layer(3, 0, crossing, [Box(0, 380, 20, 100), Fill(Bar)]),
            Layer(2, 0, origin, [Box(0, 0, width, height / 4), Fill(Sky)]),
            Layer(1, 0, origin, [Box(0, 0, width, height), Fill(Ground)]));
    }

    /// <summary>
    /// A series' cover, in a file as long as its loop: a block that changes its form through its keyframes, on the left until
    /// the middle, a triangle on the right near the end and back at it.
    /// </summary>
    public static string CreateSeries()
    {
        var origin = Still(new[] { 0, 0, 0 });
        var crossing = Moving((0, new[] { 160, 0, 0 }), (120, new[] { 400, 0, 0 }), (SeriesFrames, new[] { 160, 0, 0 }));
        var block = Square(40, 60, 100);
        // As many corners as the block, two of them in the same place.
        var triangle = Corners([500, 60], [600, 160], [500, 160], [500, 160]);
        var form = Moving((0, new[] { block }), (120, new[] { block }), (200, new[] { triangle }), (220, new[] { triangle }), (SeriesFrames, new[] { block }));
        return Write(
            640,
            360,
            SeriesFrames,
            Layer(3, 0, crossing, [Box(0, 260, 20, 100), Fill(Still(ColorOf(Bar, isGrey: false)))]),
            Layer(2, 0, origin, [new { ty = "sh", ks = form }, Fill(Still(ColorOf(FirstForm, isGrey: false)))]),
            Layer(1, 0, origin, [Box(0, 0, 640, 360), Fill(Still(ColorOf(Ground, isGrey: false)))]));
    }

    private static double[] ColorOf(Rgb color, bool isGrey)
    {
        var shown = isGrey ? color.Grey : color;
        return [shown.R / 255.0, shown.G / 255.0, shown.B / 255.0, 1];
    }

    private static object Fill(object color) => new { ty = "fl", o = Still(100), r = 1, c = color };

    private static string Write(int width, int height, int frames, params object[] layers) =>
        JsonSerializer.Serialize(new
        {
            v = "5.7.0",
            fr = 30,
            ip = 0,
            op = frames,
            w = width,
            h = height,
            nm = "check",
            ddd = 0,
            assets = Array.Empty<object>(),
            markers = new[]
            {
                new { tm = 0, cm = "loop", dr = 240 },
                new { tm = 240, cm = "finale", dr = 120 },
                new { tm = 360, cm = "finished", dr = 240 },
            }.Where(marker => marker.tm < frames),
            layers,
        });

    private static object Still(object value) => new { a = 0, k = value };

    private static object Moving(params (int Frame, object Value)[] stops) => new
    {
        a = 1,
        k = stops.Select(stop => new
        {
            t = stop.Frame,
            s = stop.Value,
            o = new { x = new[] { 0.4 }, y = new[] { 0 } },
            i = new { x = new[] { 0.6 }, y = new[] { 1 } },
        }),
    };

    private static object Box(int left, int top, int width, int height) => new
    {
        ty = "rc",
        p = Still(new[] { left + width / 2, top + height / 2 }),
        s = Still(new[] { width, height }),
        r = Still(0),
    };

    private static object Square(int left, int top, int side) =>
        Corners([left, top], [left + side, top], [left + side, top + side], [left, top + side]);

    private static object Corners(params int[][] corners)
    {
        int[][] straight = [.. corners.Select(_ => new[] { 0, 0 })];
        return new { c = true, i = straight, o = straight, v = corners };
    }

    private static object Layer(int index, int start, object position, object[] shapes, params object[] masks) => new
    {
        ddd = 0,
        ind = index,
        ty = 4,
        nm = $"{index}",
        sr = 1,
        ks = new { o = Still(100), r = Still(0), p = position, a = Still(new[] { 0, 0, 0 }), s = Still(new[] { 100, 100, 100 }) },
        ao = 0,
        hasMask = masks.Length > 0,
        masksProperties = masks,
        shapes = new object[]
        {
            new
            {
                ty = "gr",
                it = shapes.Append(new
                {
                    ty = "tr",
                    p = Still(new[] { 0, 0 }),
                    a = Still(new[] { 0, 0 }),
                    s = Still(new[] { 100, 100 }),
                    r = Still(0),
                    o = Still(100),
                }),
            },
        },
        ip = start,
        op = 600,
        st = 0,
        bm = 0,
    };
}
