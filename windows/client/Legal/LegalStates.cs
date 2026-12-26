namespace BiblePlanner.Client.Legal;

public enum LegalPageKind
{
    PRIVACY_POLICY,
    TERMS_OF_SERVICE,
}

public enum LegalBlockKind
{
    Section,
    Heading,
    Paragraph,
    Bullets,
    Callout,
    Table,
}

/// <summary>Sent back as it came.</summary>
/// <param name="Url">Set for what opens outside of the app.</param>
/// <param name="Page">Set for the other text.</param>
public sealed record LegalLinkState(string? Url, LegalPageKind? Page, string? Anchor);

public sealed record LegalSpanState(string Text, bool IsBold, LegalLinkState? Link);

/// <param name="Text">A title's or a paragraph's.</param>
/// <param name="Lines">The bullets.</param>
/// <param name="Blocks">What a callout holds.</param>
/// <param name="Rows">A table's, its header the first one.</param>
public sealed record LegalBlockState(
    LegalBlockKind Kind,
    IReadOnlyList<LegalSpanState> Text,
    IReadOnlyList<IReadOnlyList<LegalSpanState>> Lines,
    IReadOnlyList<LegalBlockState> Blocks,
    IReadOnlyList<IReadOnlyList<IReadOnlyList<LegalSpanState>>> Rows);

/// <param name="Title">Null until the device has the text.</param>
/// <param name="Focus">The block it opens scrolled to.</param>
public sealed record LegalState(
    LegalPageKind Page,
    string? Title,
    DateOnly? Updated,
    IReadOnlyList<LegalBlockState> Blocks,
    int? Focus,
    bool HasFailed);

/// <param name="Block">Where scrollTo goes, null for the top.</param>
public sealed record LegalAction(string Type, string? Url = null, int? Block = null)
{
    public const string ScrollTo = "scrollTo";
}

public static class LegalEvents
{
    public static readonly object Retry = new { type = "retry" };
    public static readonly object Back = new { type = "back" };

    public static object OpenLink(LegalLinkState link) => new { type = "openLink", link };
}
