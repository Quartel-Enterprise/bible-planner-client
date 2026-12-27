using Microsoft.UI;
using Microsoft.Windows.Storage.Pickers;
using Windows.Graphics.Imaging;
using Windows.Storage.Streams;

namespace BiblePlanner.App.EditProfile;

/// <summary>
/// A picked photo as a file the shared code can read: Java knows neither WebP nor HEIC, nor how the camera was held, so
/// Windows reads it and writes it again upright, no larger than a profile photo needs.
/// </summary>
internal static class PhotoFile
{
    private const uint LongestSide = 2048;
    // Far longer than framing a photo takes, so only what a closed app left behind is that old.
    private static readonly TimeSpan KeptTime = TimeSpan.FromDays(1);
    private static readonly string Folder = Path.Combine(Path.GetTempPath(), "BiblePlanner", "photos");

    // The last one made, which is the only one that can still be needed.
    private static string? _prepared;

    // The kinds the picker offers.
    private static readonly string[] Extensions = [".jpg", ".jpeg", ".png", ".webp", ".heic", ".bmp", ".gif"];

    /// <summary>Null when none was picked. Throws for a file that isn't a photo Windows can read.</summary>
    public static async Task<string?> PickAsync(nint window)
    {
        var picker = new FileOpenPicker(Win32Interop.GetWindowIdFromWindow(window))
        {
            SuggestedStartLocation = PickerLocationId.PicturesLibrary,
            ViewMode = PickerViewMode.Thumbnail,
        };
        foreach (var extension in Extensions) picker.FileTypeFilter.Add(extension);
        return await picker.PickSingleFileAsync() is { } picked ? await PrepareAsync(picked.Path) : null;
    }

    private static async Task<string> PrepareAsync(string picked)
    {
        await using var source = File.OpenRead(picked);
        var decoder = await BitmapDecoder.CreateAsync(source.AsRandomAccessStream());
        var scale = Math.Min(1, (double)LongestSide / Math.Max(decoder.PixelWidth, decoder.PixelHeight));
        // Without the alpha, which a JPEG doesn't have, what is see-through gets black.
        using var photo = await decoder.GetSoftwareBitmapAsync(
            BitmapPixelFormat.Bgra8,
            BitmapAlphaMode.Ignore,
            new BitmapTransform
            {
                ScaledWidth = Math.Max(1, (uint)(decoder.PixelWidth * scale)),
                ScaledHeight = Math.Max(1, (uint)(decoder.PixelHeight * scale)),
                InterpolationMode = BitmapInterpolationMode.Fant,
            },
            ExifOrientationMode.RespectExifOrientation,
            ColorManagementMode.ColorManageToSRgb);
        using var stream = new InMemoryRandomAccessStream();
        var encoder = await BitmapEncoder.CreateAsync(BitmapEncoder.JpegEncoderId, stream);
        encoder.SetSoftwareBitmap(photo);
        await encoder.FlushAsync();
        foreach (var old in Directory.CreateDirectory(Folder).EnumerateFiles())
        {
            if (DateTime.UtcNow - old.CreationTimeUtc > KeptTime) Delete(old.FullName);
        }
        var path = Path.Combine(Folder, $"{Guid.NewGuid():N}.jpg");
        await using var file = File.Create(path);
        DeletePrepared();
        _prepared = path;
        await stream.GetInputStreamAt(0).AsStreamForRead().CopyToAsync(file);
        return path;
    }

    /// <summary>Deletes the last photo this made, once nothing shows it.</summary>
    public static void DeletePrepared()
    {
        if (_prepared is { } prepared) Delete(prepared);
        _prepared = null;
    }

    private static void Delete(string path)
    {
        try
        {
            File.Delete(path);
        }
        catch (Exception exception) when (exception is IOException or UnauthorizedAccessException)
        {
            AppLog.Write($"A picked photo stays: {exception.Message}");
        }
    }
}
