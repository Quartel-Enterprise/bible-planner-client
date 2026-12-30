using BiblePlanner.Client.App;
using BiblePlanner.Client.Localization;

namespace BiblePlanner.Client.Paywall;

public enum PaywallContent
{
    Loading,
    Loaded,
    Failed,
}

public enum PaywallPlan
{
    Monthly,
    Annual,
}

public enum PaywallFeature
{
    DayStudy,
    ChapterStudy,
    Chat,
    ChapterListening,
    Episodes,
    AdFree,
    UnlimitedNotes,
    HighlightColors,
    ShareImageStyle,
}

public enum PaywallOperation
{
    PURCHASE,
    RESTORE,
}

public enum PaywallLegalLink
{
    TERMS_OF_SERVICE,
    PRIVACY_POLICY,
}

public enum PaywallError
{
    PURCHASE_CANCELLED,
    NETWORK,
    PAYMENT_PENDING,
    RESTORE_PURCHASE_FAILED,
    BROWSER_CHECKOUT_NOT_CONFIRMED,
    UNKNOWN,
}

/// <param name="SavePercentage">Null for a plan that saves nothing.</param>
public sealed record PaywallPlanState(PaywallPlan Type, string Price, int? SavePercentage, bool IsSelected);

/// <param name="MaxFreeNotes">What the free plan stops at, which the unlimited notes say.</param>
/// <param name="Operation">Null while nothing is being bought or restored.</param>
/// <param name="StoreName">Who takes the payment.</param>
public sealed record PaywallState(
    PaywallContent Content,
    IReadOnlyList<PaywallPlanState> Plans,
    IReadOnlyList<PaywallFeature> Features,
    int? MaxFreeNotes,
    PaywallOperation? Operation,
    string StoreName);

/// <param name="Url">What openLink opens.</param>
/// <param name="Error">What showError says.</param>
public sealed record PaywallAction(string Type, string? Url = null, PaywallError? Error = null, string? StoreName = null)
{
    /// <summary>Null when there is nothing to say.</summary>
    public AppNotice? ToNotice(AppStrings strings) => Error switch
    {
        null => null,
        PaywallError.PURCHASE_CANCELLED => AppNotice.Information(strings.Get("paywall_error_purchase_cancelled")),
        PaywallError.NETWORK => AppNotice.Error(strings.Get("paywall_error_network")),
        PaywallError.PAYMENT_PENDING => AppNotice.Information(strings.Get("paywall_error_payment_pending")),
        PaywallError.RESTORE_PURCHASE_FAILED => AppNotice.Error(strings.Get("paywall_error_restore_purchase", StoreName ?? "")),
        PaywallError.BROWSER_CHECKOUT_NOT_CONFIRMED =>
            AppNotice.Information(strings.Get("paywall_error_browser_checkout_not_confirmed")),
        _ => AppNotice.Error(strings.Get("paywall_error_unknown")),
    };
}

/// <summary>What the paywall sends the shared code, as the bridge reads it.</summary>
public static class PaywallEvents
{
    public static readonly object Subscribe = new { type = "subscribe" };

    /// <summary>Opens the checkout's page again, for one that was closed.</summary>
    public static readonly object ReopenCheckout = new { type = "reopenCheckout" };

    public static readonly object Restore = new { type = "restore" };
    public static readonly object Retry = new { type = "retry" };
    public static readonly object Back = new { type = "back" };

    public static object SelectPlan(PaywallPlan plan) => new { type = "selectPlan", plan };

    public static object OpenLegal(PaywallLegalLink link) => new { type = "openLegal", link };
}
