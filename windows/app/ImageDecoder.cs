using Microsoft.UI.Xaml.Media.Imaging;
using Windows.Storage.Streams;

namespace BiblePlanner.App;

/// <summary>Reads the images the shared code sends whole.</summary>
internal static class ImageDecoder
{
    /// <summary>Null for one that can't be read.</summary>
    /// <param name="base64">The image's file.</param>
    /// <param name="width">How wide to keep it, 0 for as it is.</param>
    public static async Task<BitmapImage?> DecodeAsync(string base64, int width = 0)
    {
        try
        {
            using var stream = new InMemoryRandomAccessStream();
            using (var writer = new DataWriter(stream.GetOutputStreamAt(0)))
            {
                writer.WriteBytes(Convert.FromBase64String(base64));
                await writer.StoreAsync();
            }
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
