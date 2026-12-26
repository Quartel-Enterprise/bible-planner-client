using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Media.Imaging;
using Windows.Storage.Streams;

namespace BiblePlanner.App.Profile;

/// <summary>Reads the photo of an account by the address the shared code gives.</summary>
internal static class PhotoLoader
{
    private const string DataPrefix = "data:image/jpeg;base64,";
    // Twice the largest picture, for a display with that scale.
    private const int DecodedWidth = 160;

    /// <summary>Puts it in a picture, whose initials stay until it loads and for one that doesn't.</summary>
    public static async void Show(PersonPicture picture, string? address)
    {
        picture.ProfilePicture = null;
        // Which photo it is for: another one may be asked for while this one is read.
        picture.Tag = address;
        var photo = await LoadAsync(address);
        if (ReferenceEquals(picture.Tag, address)) picture.ProfilePicture = photo;
    }

    /// <summary>Null for no photo. One of a page goes on loading once it is shown, and may still fail.</summary>
    /// <param name="address">A page's, or a data address with the photo itself, for one not uploaded yet.</param>
    public static async Task<BitmapImage?> LoadAsync(string? address)
    {
        if (address?.StartsWith(DataPrefix, StringComparison.Ordinal) != true)
        {
            return Uri.TryCreate(address, UriKind.Absolute, out var url) && url.Scheme == Uri.UriSchemeHttps
                ? new BitmapImage(url) { DecodePixelWidth = DecodedWidth }
                : null;
        }
        return await DecodeAsync(address[DataPrefix.Length..], DecodedWidth);
    }

    /// <summary>Reads an image given whole, null for one that can't be read.</summary>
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
