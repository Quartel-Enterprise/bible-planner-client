using BiblePlanner.Client.Localization;

namespace BiblePlanner.Client.Donation;

public enum DonationSection
{
    BITCOIN,
    USDT,
    PIX,
    GITHUB,
}

public enum DonationType
{
    BTC_ONCHAIN,
    BTC_LIGHTNING,
    USDT_ERC20,
    USDT_TRC20,
    PIX,
}

public sealed record DonationAddressState(DonationType Type, string Address)
{
    public string Title(AppStrings strings) => strings.Get(Type switch
    {
        DonationType.BTC_ONCHAIN => "donation_onchain",
        DonationType.BTC_LIGHTNING => "donation_lightning",
        DonationType.USDT_ERC20 => "donation_erc20",
        DonationType.USDT_TRC20 => "donation_trc20",
        _ => "donation_pix_random_key",
    });
}

/// <param name="Addresses">Empty for GitHub, whose page opens instead.</param>
public sealed record DonationSectionState(DonationSection Kind, bool IsExpanded, IReadOnlyList<DonationAddressState> Addresses)
{
    public string Title(AppStrings strings) => strings.Get(Name);

    public string Description(AppStrings strings) => strings.Get($"{Name}_description");

    private string Name => Kind switch
    {
        DonationSection.BITCOIN => "donation_bitcoin",
        DonationSection.USDT => "donation_usdt",
        DonationSection.PIX => "donation_pix",
        _ => "donation_gh_sponsors",
    };
}

/// <param name="Copied">The address copied last, null for none.</param>
public sealed record DonationState(IReadOnlyList<DonationSectionState> Sections, DonationType? Copied);

/// <param name="Text">What copy copies.</param>
/// <param name="Url">What openLink opens.</param>
public sealed record DonationAction(string Type, string? Text = null, string? Url = null);

/// <param name="Picture">In base64, null when it couldn't be read.</param>
public sealed record PixQrState(string? Picture);

/// <summary>What the donations send the shared code, as the bridge reads it.</summary>
public static class DonationEvents
{
    public static readonly object OpenPixQr = new { type = "openPixQr" };
    public static readonly object Close = new { type = "close" };

    public static readonly object OpenSponsors = new { type = "openSponsors" };

    public static object SetExpanded(DonationSection section, bool isExpanded) => new { type = "setExpanded", section, isExpanded };

    public static object Copy(DonationType address) => new { type = "copy", address };
}
