using BiblePlanner.Client.App;
using BiblePlanner.Client.Localization;

namespace BiblePlanner.Client.EditProfile;

/// <param name="Name">Null for an account without one.</param>
public sealed record EditNameState(bool IsLoaded, string? Name);

public sealed record EditNameAction(string Type);

/// <param name="PhotoUrl">Null without a photo.</param>
public sealed record PhotoSourceState(string? Name, string? PhotoUrl, bool CanUseProvider, bool CanRemove);

public enum EditProfileMessage
{
    PHOTO_SYNCED,
    PHOTO_REMOVED,
    PHOTO_UPDATED,
    PHOTO_UNREADABLE,
    PHOTO_TOO_LARGE,
}

public sealed record PhotoAction(string Type, EditProfileMessage Message)
{
    public AppNotice ToNotice(AppStrings strings) =>
        IsRefused ? AppNotice.Error(TextOf(Message, strings)) : AppNotice.Success(TextOf(Message, strings));

    /// <summary>The picked photo can't be used.</summary>
    public bool IsRefused => Message is EditProfileMessage.PHOTO_UNREADABLE or EditProfileMessage.PHOTO_TOO_LARGE;

    public static string TextOf(EditProfileMessage message, AppStrings strings) =>
        strings.Get($"edit_profile_{message.ToString().ToLowerInvariant()}");
}

/// <summary>
/// The photo is drawn centered on the circle, its shorter side as long as the diameter, then scaled (a negative scale mirrors
/// it), turned by the rotation in degrees and moved by the offsets.
/// </summary>
/// <param name="Width">0 until the photo loads.</param>
public sealed record CropPhotoState(
    string Path,
    int Width,
    int Height,
    double Zoom,
    double MinZoom,
    double MaxZoom,
    double OffsetX,
    double OffsetY,
    int Rotation,
    double ScaleX,
    double ScaleY)
{
    public bool IsLoaded => Width > 0 && Height > 0;

    /// <summary>The photo's size where its shorter side fills a circle of this diameter.</summary>
    public (double Width, double Height) SizeIn(double diameter)
    {
        var scale = diameter / Math.Min(Width, Height);
        return (Width * scale, Height * scale);
    }
}

public static class EditProfileEvents
{
    public static readonly object ChangeName = new { type = "changeName" };
    public static readonly object ChangePhoto = new { type = "changePhoto" };
    public static readonly object Close = new { type = "close" };
}

public static class PhotoSourceEvents
{
    public static readonly object UseProvider = new { type = "useProvider" };
    public static readonly object Remove = new { type = "remove" };
    public static readonly object OpenPicker = new { type = "openPicker" };
    public static readonly object Close = new { type = "close" };

    public static object Pick(string path) => new { type = "pick", path };
}

public static class CropPhotoEvents
{
    public static readonly object FlipHorizontal = new { type = "flipHorizontal" };
    public static readonly object FlipVertical = new { type = "flipVertical" };
    public static readonly object Rotate = new { type = "rotate" };
    public static readonly object FailToDecode = new { type = "failToDecode" };
    public static readonly object Confirm = new { type = "confirm" };
    public static readonly object Cancel = new { type = "cancel" };

    public static object Measure(double circleDiameter) => new { type = "measure", circleDiameter };

    public static object Move(double x, double y, double zoomChange) => new { type = "move", x, y, zoomChange };

    public static object Zoom(double zoom) => new { type = "zoom", zoom };
}
