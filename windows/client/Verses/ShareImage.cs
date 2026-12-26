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

/// <param name="FileName">What the image is saved as.</param>
/// <param name="HasStreak">Whether there is a streak to put on the card.</param>
/// <param name="StreakDays">Null while it isn't on the card.</param>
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
    bool HasWatermark);

public static class ShareImageEvents
{
    public static readonly object ToggleStreak = new { type = "toggleStreak" };
    public static readonly object Shared = new { type = "shared" };
    public static readonly object Saved = new { type = "saved" };
    public static readonly object Dismiss = new { type = "dismiss" };

    public static object SelectBackground(string key) => new { type = "selectBackground", key };

    public static object SelectFont(ShareCardFont font) => new { type = "selectFont", font };
}
