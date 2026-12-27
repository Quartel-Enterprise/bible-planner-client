using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Media.Imaging;

namespace BiblePlanner.App.Profile;

/// <summary>Reads the photo of an account by the address the shared code gives.</summary>
internal static class PhotoLoader
{
    private const string DataPrefix = "data:image/jpeg;base64,";
    // Twice the largest picture, but for the enlarged one, for a display with that scale.
    private const int UsualWidth = 160;

    /// <summary>Puts it in a picture, whose initials stay until it loads and for one that doesn't.</summary>
    public static async void Show(PersonPicture picture, string? address, int decodedWidth = UsualWidth)
    {
        picture.ProfilePicture = null;
        // Which photo it is for: another one may be asked for while this one is read.
        picture.Tag = address;
        var photo = await LoadAsync(address, decodedWidth);
        if (ReferenceEquals(picture.Tag, address)) picture.ProfilePicture = photo;
    }

    /// <summary>Null for no photo. One of a page goes on loading once it is shown, and may still fail.</summary>
    /// <param name="address">A page's, or a data address with the photo itself, for one not uploaded yet.</param>
    public static async Task<BitmapImage?> LoadAsync(string? address, int decodedWidth = UsualWidth)
    {
        if (address?.StartsWith(DataPrefix, StringComparison.Ordinal) != true)
        {
            return Uri.TryCreate(address, UriKind.Absolute, out var url) && url.Scheme == Uri.UriSchemeHttps
                ? new BitmapImage(url) { DecodePixelWidth = decodedWidth }
                : null;
        }
        return await ImageDecoder.DecodeAsync(address[DataPrefix.Length..], decodedWidth);
    }
}
