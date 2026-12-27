namespace BiblePlanner.Client.Verses;

public enum ShareCardFont
{
    LORA,
    PLAYFAIR,
    DM_SERIF,
    GARAMOND,
    CAVEAT,
    MONTSERRAT,
}

/// <summary>ARGB values. The card's background goes from the start, at its top left corner, to the end.</summary>
public sealed record CardColorsState(uint Start, uint End, uint Text, uint Subtitle);

public sealed record CardBackgroundState(string Key, CardColorsState Colors, bool IsSelected);

/// <summary>The card's own color, with its hue from 0 to 360 and its lightness between the two its text reads over.</summary>
/// <param name="Saturation">Always the same one, from 0 to 100.</param>
/// <param name="IsSelected">Whether it is the card's background.</param>
public sealed record CardCustomColorState(
    int Hue,
    int Saturation,
    int Lightness,
    int LowestLightness,
    int HighestLightness,
    bool IsSelected,
    bool IsPickerOpen);

/// <summary>What happens once in the image's page, named by its type.</summary>
public sealed record ShareImageAction(string Type)
{
    public const string PickPhoto = "pickPhoto";
    public const string PhotoFailed = "photoFailed";
}

/// <param name="FileName">What the image is saved as.</param>
/// <param name="HasStreak">Whether there is a streak to put on the card.</param>
/// <param name="StreakDays">Null while it isn't on the card.</param>
/// <param name="PhotoPath">The photo behind the card's colors, null without one.</param>
/// <param name="IsPro">Whether the custom color, the photo and leaving the mark out are there to use.</param>
public sealed record ShareImageState(
    bool IsReady,
    string Quote,
    string Reference,
    string VersionAbbreviation,
    string FileName,
    CardColorsState Colors,
    IReadOnlyList<CardBackgroundState> Backgrounds,
    ShareCardFont Font,
    IReadOnlyList<ShareCardFont> Fonts,
    bool HasStreak,
    int? StreakDays,
    bool HasWatermark,
    CardCustomColorState CustomColor,
    string? PhotoPath,
    bool IsPro);

public static class ShareImageEvents
{
    public static readonly object ToggleStreak = new { type = "toggleStreak" };
    public static readonly object ToggleWatermark = new { type = "toggleWatermark" };

    /// <summary>Takes the custom color and opens its sliders, or closes them.</summary>
    public static readonly object ToggleCustomColor = new { type = "toggleCustomColor" };

    public static readonly object OpenPhotos = new { type = "openPhotos" };
    public static readonly object FailPhoto = new { type = "failPhoto" };
    public static readonly object Shared = new { type = "shared" };
    public static readonly object Saved = new { type = "saved" };
    public static readonly object Dismiss = new { type = "dismiss" };

    public static object SelectBackground(string key) => new { type = "selectBackground", key };

    public static object ChangeCustomColor(int hue, int lightness) => new { type = "changeCustomColor", hue, lightness };

    public static object PickPhoto(string path) => new { type = "pickPhoto", path };

    public static object SelectFont(ShareCardFont font) => new { type = "selectFont", font };
}
