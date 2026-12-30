namespace BiblePlanner.Client.Subscription;

public enum SubscriptionContent
{
    Loading,
    Free,
    Loaded,
}

public enum SubscriptionPlan
{
    MONTHLY,
    ANNUAL,
    UNKNOWN,
}

public enum SubscriptionStore
{
    APP_STORE,
    PLAY_STORE,
    WEB,
}

/// <summary>Where a subscription is changed and canceled: only where it was bought.</summary>
public enum SubscriptionManagement
{
    IN_APP,
    /// <summary>The subscriber portal, for one bought here or on the website.</summary>
    PORTAL,
    /// <summary>Bought on the website, whose portal wasn't handed out.</summary>
    WEBSITE,
    GOOGLE_PLAY,
    APP_STORE_OTHER_APP,
    APP_STORE_ELSEWHERE,
    /// <summary>Given by the team, with nothing to change or cancel.</summary>
    GRANTED,
}

public enum SubscriptionDialog
{
    CONFIRM_PLAN_SWITCH,
    CONFIRM_CANCEL,
}

/// <summary>What Pro gives, as the shared code names it.</summary>
public enum ProPerk
{
    DAY_STUDY,
    CHAT,
    LISTENING,
    AD_FREE,
}

/// <param name="Price">Null when the prices couldn't be read.</param>
/// <param name="SavingsPercent">Null for a plan that saves nothing.</param>
public sealed record PlanSwitchState(SubscriptionPlan Target, string? Price, int? SavingsPercent);

/// <param name="Store">Null for a Pro that was granted.</param>
/// <param name="HasManagePage">Whether there is a page to manage it.</param>
/// <param name="PlanSwitch">Null when there is no plan to change to.</param>
/// <param name="Dialog">What waits for a confirmation, null for nothing.</param>
public sealed record LoadedSubscriptionState(
    SubscriptionPlan Plan,
    DateOnly? PurchaseDate,
    DateOnly? ExpirationDate,
    bool IsEndless,
    bool WillRenew,
    SubscriptionStore? Store,
    SubscriptionManagement Management,
    bool HasManagePage,
    PlanSwitchState? PlanSwitch,
    bool IsOffline,
    SubscriptionDialog? Dialog);

/// <param name="Loaded">Null for an account without a subscription, and while that isn't known.</param>
/// <param name="Perks">What Pro gives in this app.</param>
public sealed record SubscriptionState(SubscriptionContent Content, LoadedSubscriptionState? Loaded, IReadOnlyList<ProPerk> Perks);

/// <summary>What the subscription's page sends the shared code, as the bridge reads it.</summary>
public static class SubscriptionEvents
{
    public static readonly object Manage = new { type = "manage" };
    public static readonly object SwitchPlan = new { type = "switchPlan" };
    public static readonly object ConfirmSwitch = new { type = "confirmSwitch" };
    public static readonly object CancelSubscription = new { type = "cancelSubscription" };
    public static readonly object ConfirmCancel = new { type = "confirmCancel" };
    public static readonly object KeepPro = new { type = "keepPro" };
    public static readonly object DismissDialog = new { type = "dismissDialog" };
    public static readonly object SeePro = new { type = "seePro" };
    public static readonly object Back = new { type = "back" };
}
