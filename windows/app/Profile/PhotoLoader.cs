using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Media.Imaging;
using Windows.Storage.Streams;

namespace BiblePlanner.App.Profile;

/// <summary>Puts a photo in a picture, whose initials stay until it loads and for one that doesn't.</summary>
internal static class PhotoLoader
{
    private const string DataPrefix = "data:image/jpeg;base64,";
    // Twice the largest picture, for a display with that scale.
    private const int DecodedWidth = 160;

    /// <param name="address">A page's, or a data address with the photo itself, for one not uploaded yet.</param>
    public static async void Show(PersonPicture picture, string? address)
    {
        picture.ProfilePicture = null;
        // Which photo it is for: another one may be asked for while this one is read.
        picture.Tag = address;
        if (address?.StartsWith(DataPrefix, StringComparison.Ordinal) != true)
        {
            if (Uri.TryCreate(address, UriKind.Absolute, out var url) && url.Scheme == Uri.UriSchemeHttps)
            {
                picture.ProfilePicture = new BitmapImage(url) { DecodePixelWidth = DecodedWidth };
            }
            return;
        }
        try
        {
            using var stream = new InMemoryRandomAccessStream();
            using (var writer = new DataWriter(stream.GetOutputStreamAt(0)))
            {
                writer.WriteBytes(Convert.FromBase64String(address[DataPrefix.Length..]));
                await writer.StoreAsync();
            }
            var photo = new BitmapImage { DecodePixelWidth = DecodedWidth };
            await photo.SetSourceAsync(stream);
            if (ReferenceEquals(picture.Tag, address)) picture.ProfilePicture = photo;
        }
        catch (Exception exception)
        {
            AppLog.Write($"The new photo didn't show: {exception.Message}");
        }
    }
}
