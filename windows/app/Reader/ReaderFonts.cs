using BiblePlanner.Client.Reader;
using BiblePlanner.Client.Verses;
using Microsoft.UI.Xaml.Media;

namespace BiblePlanner.App.Reader;

/// <summary>The fonts the text can be read in, by the family name inside each file.</summary>
public static class ReaderFonts
{
    private static readonly Dictionary<ReaderFont, FontFamily> Families = [];
    private static readonly Dictionary<ShareCardFont, FontFamily> CardFamilies = [];

    /// <summary>The font of the chapters' titles, whichever the text has, as on the other apps.</summary>
    public static FontFamily Title => Of(ReaderFont.LORA);

    public static FontFamily Of(ReaderFont font)
    {
        if (!Families.TryGetValue(font, out var family)) Families[font] = family = new FontFamily(SourceOf(font));
        return family;
    }

    /// <summary>A font of the card a passage is shared as.</summary>
    public static FontFamily Of(ShareCardFont font)
    {
        if (!CardFamilies.TryGetValue(font, out var family)) CardFamilies[font] = family = new FontFamily(SourceOf(font));
        return family;
    }

    private static string SourceOf(ShareCardFont font) => font switch
    {
        ShareCardFont.PLAYFAIR => FileOf("playfair_display.ttf", "Playfair Display"),
        ShareCardFont.DM_SERIF => FileOf("dm_serif_display.ttf", "DM Serif Display"),
        ShareCardFont.GARAMOND => SourceOf(ReaderFont.GARAMOND),
        ShareCardFont.CAVEAT => FileOf("caveat.ttf", "Caveat"),
        ShareCardFont.MONTSERRAT => FileOf("montserrat.ttf", "Montserrat Thin"),
        _ => SourceOf(ReaderFont.LORA),
    };

    private static string SourceOf(ReaderFont font) => font switch
    {
        ReaderFont.LITERATA => FileOf("literata.ttf", "Literata"),
        ReaderFont.GARAMOND => FileOf("eb_garamond.ttf", "EB Garamond"),
        ReaderFont.CRIMSON => FileOf("crimson_pro.ttf", "Crimson Pro"),
        ReaderFont.BITTER => FileOf("bitter.ttf", "Bitter Thin"),
        ReaderFont.SYSTEM => "Segoe UI Variable Text",
        ReaderFont.NUNITO => FileOf("nunito_sans.ttf", "Nunito Sans 12pt ExtraLight 12pt"),
        ReaderFont.ATKINSON => FileOf("atkinson_hyperlegible.ttf", "Atkinson Hyperlegible"),
        ReaderFont.DYSLEXIC => FileOf("open_dyslexic.otf", "OpenDyslexic"),
        _ => FileOf("lora.ttf", "Lora"),
    };

    // The family as the file itself names it, which in a variable font may carry the name of one of its weights.
    private static string FileOf(string file, string family) => $"ms-appx:///Assets/Fonts/{file}#{family}";
}
