using Microsoft.UI.Xaml.Media.Imaging;
using Windows.Storage.Streams;

namespace BiblePlanner.App;

/// <summary>Reads the images the shared code sends whole.</summary>
internal static class ImageDecoder
{
    /// <summary>Null for one that can't be read.</summary>
    /// <param name="base64">The image's file.</param>
    /// <param name="width">How wide to keep it, 0 for as it is.</param>
    public static Task<BitmapImage?> DecodeAsync(string base64, int width = 0) => ReadAsync(
        async () =>
        {
            // Before the stream, which a text that isn't base64 would leave open.
            var bytes = Convert.FromBase64String(base64);
            var stream = new InMemoryRandomAccessStream();
            using var writer = new DataWriter(stream.GetOutputStreamAt(0));
            writer.WriteBytes(bytes);
            await writer.StoreAsync();
            return stream;
        },
        width);

    /// <summary>Null for one that can't be read.</summary>
    public static Task<BitmapImage?> DecodeFileAsync(string path) =>
        ReadAsync(() => Task.FromResult(File.OpenRead(path).AsRandomAccessStream()), width: 0);

    private static async Task<BitmapImage?> ReadAsync(Func<Task<IRandomAccessStream>> open, int width)
    {
        try
        {
            using var stream = await open();
            var image = new BitmapImage { DecodePixelWidth = width };
            await image.SetSourceAsync(stream);
            return image;
        }
        catch (Exception exception)
        {
            AppLog.Write($"The image didn't show: {exception.Message}");
            return null;
        }
    }
}
