using BiblePlanner.App.Reader;
using BiblePlanner.Client.Localization;
using BiblePlanner.Client.Verses;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Media;
using Microsoft.UI.Xaml.Media.Imaging;
using Windows.Graphics.Imaging;
using Windows.Storage.Streams;
using Windows.UI;

namespace BiblePlanner.App.Verses;

/// <summary>The passage as a card, which is both the preview and the image.</summary>
public sealed partial class ShareCard : UserControl
{
    // Times the size the card is designed in.
    private const double DesignScale = 3;
    private const double StandardDpi = 96;
    private readonly TextBlock _probe = new()
    {
        FontStyle = Windows.UI.Text.FontStyle.Italic,
        IsTextScaleFactorEnabled = false,
        LineStackingStrategy = LineStackingStrategy.BlockLineHeight,
        TextWrapping = TextWrapping.Wrap,
    };

    private string _quote = "";

    public ShareCard() => InitializeComponent();

    public static Color ColorOf(uint argb) =>
        Color.FromArgb((byte)(argb >> 24), (byte)(argb >> 16), (byte)(argb >> 8), (byte)argb);

    public static FontFamily FontOf(ShareCardFont font) => ReaderFonts.Of(font);

    public void Update(ShareImageState state, AppStrings strings)
    {
        StartStop.Color = ColorOf(state.Colors.Start);
        EndStop.Color = ColorOf(state.Colors.End);
        Gradient.EndPoint = new Windows.Foundation.Point(state.PhotoPath is null ? 1 : 0, 1);
        var text = new SolidColorBrush(ColorOf(state.Colors.Text));
        var subtitle = new SolidColorBrush(ColorOf(state.Colors.Subtitle));
        (Mark.Foreground, Reference.Foreground) = (subtitle, subtitle);
        (Quote.Foreground, StreakText.Foreground, WatermarkText.Foreground, Flame.Fill) = (text, text, text, text);
        Mark.FontFamily = Quote.FontFamily = _probe.FontFamily = FontOf(state.Font);
        _quote = state.Quote;
        Reference.Text = $"{state.Reference.ToUpper(strings.Culture)} · {state.VersionAbbreviation}";
        Streak.Visibility = Visible.With(state.StreakDays);
        StreakText.Text = state.StreakDays is { } days ? strings.GetPlural("share_verse_streak_days", days) : "";
        Watermark.Visibility = Visible.When(state.HasWatermark);
        Watermark.Margin = new Thickness(0, state.StreakDays is null ? 48 : 30, 0, 0);
        WatermarkText.Text = strings.Get("share_verse_app_name");
        FitQuote();
    }

    /// <param name="photo">What is behind the colors, null for nothing.</param>
    public void ShowPhoto(ImageSource? photo) => Photo.ImageSource = photo;

    /// <summary>The card as a PNG: its own size times the screen's scale.</summary>
    public async Task<byte[]> RenderAsync()
    {
        var bitmap = new RenderTargetBitmap();
        await bitmap.RenderAsync(Face);
        var pixels = await bitmap.GetPixelsAsync();
        using var stream = new InMemoryRandomAccessStream();
        var encoder = await BitmapEncoder.CreateAsync(BitmapEncoder.PngEncoderId, stream);
        var bytes = new byte[pixels.Length];
        using (var reader = DataReader.FromBuffer(pixels)) reader.ReadBytes(bytes);
        encoder.SetPixelData(
            BitmapPixelFormat.Bgra8,
            BitmapAlphaMode.Premultiplied,
            (uint)bitmap.PixelWidth,
            (uint)bitmap.PixelHeight,
            StandardDpi,
            StandardDpi,
            bytes);
        await encoder.FlushAsync();
        var png = new byte[stream.Size];
        using var result = new DataReader(stream.GetInputStreamAt(0));
        await result.LoadAsync((uint)stream.Size);
        result.ReadBytes(png);
        return png;
    }

    private void OnRoomChanged(object sender, SizeChangedEventArgs e) => FitQuote();

    private void FitQuote()
    {
        if (QuoteRoom.ActualHeight <= 0) return;
        var (size, text) = QuoteFit.In(QuoteRoom.ActualHeight / DesignScale, _quote, LinesOf);
        Quote.FontSize = size * DesignScale;
        Quote.LineHeight = Quote.FontSize * QuoteFit.LineHeight;
        Quote.Text = text;
    }

    private int LinesOf(string text, double size)
    {
        _probe.Text = text;
        _probe.FontSize = size * DesignScale;
        _probe.LineHeight = _probe.FontSize * QuoteFit.LineHeight;
        _probe.Measure(new Windows.Foundation.Size(QuoteRoom.ActualWidth, double.PositiveInfinity));
        return (int)Math.Round(_probe.DesiredSize.Height / _probe.LineHeight);
    }
}
