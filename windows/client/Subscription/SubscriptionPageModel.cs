using BiblePlanner.Client.App;
using BiblePlanner.Client.Localization;

namespace BiblePlanner.Client.Subscription;

/// <summary>Something about the subscription, by its name.</summary>
public sealed record SubscriptionFact(string Label, string Value);

/// <summary>The question before changing the plan.</summary>
public sealed record PlanSwitchQuestion(string Title, string Message, string Confirm, string Dismiss);

/// <summary>The question before canceling, with what is lost and what is kept.</summary>
public sealed record CancellationQuestion(
    string Title,
    string Message,
    IReadOnlyList<string> Lost,
    string Kept,
    string Note,
    string Keep,
    string Cancel);

/// <summary>A Pro subscription: draws nothing, only turns the shared state into what the page binds to.</summary>
public sealed class SubscriptionPageModel(Func<object, Task> send) : Observable
{
    private readonly LeaveOnce _leave = new(send, SubscriptionEvents.Back, TimeProvider.System);
    private SubscriptionState? _state;
    private AppTexts? _texts;
    private bool _isLoading = true;
    private bool _isFree;
    private bool _isLoaded;
    private bool _isOffline;
    private bool _canAct;
    private bool _canCancel;
    private string _title = "";
    private string _price = "";
    private string _status = "";
    private string _notice = "";
    private string _manage = "";
    private string _switchTitle = "";
    private string _switchSaving = "";
    private string _switchPrice = "";
    private string _switch = "";
    private string _billedBy = "";
    private IReadOnlyList<SubscriptionFact> _facts = [];
    private IReadOnlyList<string> _perks = [];

    public bool IsLoading { get => _isLoading; private set => Set(ref _isLoading, value); }

    /// <summary>Whether the account has no subscription, or not anymore.</summary>
    public bool IsFree { get => _isFree; private set => Set(ref _isFree, value); }

    public bool IsLoaded { get => _isLoaded; private set => Set(ref _isLoaded, value); }

    /// <summary>Whether what it offers waits for a connection.</summary>
    public bool IsOffline { get => _isOffline; private set => Set(ref _isOffline, value); }

    public bool CanAct { get => _canAct; private set => Set(ref _canAct, value); }

    /// <summary>Whether it is canceled from here, and wasn't yet.</summary>
    public bool CanCancel { get => _canCancel; private set => Set(ref _canCancel, value); }

    public string Title { get => _title; private set => Set(ref _title, value); }

    /// <summary>That nothing is charged, for a Pro that was granted; empty for the others.</summary>
    public string Price { get => _price; private set => Set(ref _price, value); }

    public string Status { get => _status; private set => Set(ref _status, value); }
    public IReadOnlyList<SubscriptionFact> Facts { get => _facts; private set => Set(ref _facts, value); }

    /// <summary>That it was canceled, or where it is managed; empty for nothing to say.</summary>
    public string Notice { get => _notice; private set => Set(ref _notice, value); }

    /// <summary>What opens the page that manages it, empty without one.</summary>
    public string Manage { get => _manage; private set => Set(ref _manage, value); }

    /// <summary>The other plan, empty when there is none to change to.</summary>
    public string SwitchTitle { get => _switchTitle; private set => Set(ref _switchTitle, value); }

    public string SwitchSaving { get => _switchSaving; private set => Set(ref _switchSaving, value); }
    public string SwitchPrice { get => _switchPrice; private set => Set(ref _switchPrice, value); }
    public string Switch { get => _switch; private set => Set(ref _switch, value); }

    /// <summary>Who charges for it, empty for one not managed from here.</summary>
    public string BilledBy { get => _billedBy; private set => Set(ref _billedBy, value); }

    /// <summary>What Pro gives.</summary>
    public IReadOnlyList<string> Perks { get => _perks; private set => Set(ref _perks, value); }

    /// <summary>What waits for a confirmation, null for nothing.</summary>
    public SubscriptionDialog? Dialog => _state?.Loaded?.Dialog;

    public void UpdateTexts(AppTexts texts)
    {
        _texts = texts;
        Draw();
    }

    public void Update(SubscriptionState state)
    {
        var dialog = Dialog;
        _state = state;
        Draw();
        // Last, for a question that opens to find the rest up to date.
        if (Dialog != dialog) Notify(nameof(Dialog));
    }

    public Task ManageAsync() => send(SubscriptionEvents.Manage);

    public Task SwitchPlanAsync() => send(SubscriptionEvents.SwitchPlan);

    public Task ConfirmSwitchAsync() => send(SubscriptionEvents.ConfirmSwitch);

    public Task CancelAsync() => send(SubscriptionEvents.CancelSubscription);

    public Task ConfirmCancelAsync() => send(SubscriptionEvents.ConfirmCancel);

    public Task KeepProAsync() => send(SubscriptionEvents.KeepPro);

    public Task DismissDialogAsync() => send(SubscriptionEvents.DismissDialog);

    public Task SeeProAsync() => send(SubscriptionEvents.SeePro);

    public Task GoBackAsync() => _leave.LeaveAsync();

    /// <summary>Null without a plan to change to.</summary>
    public PlanSwitchQuestion? PlanSwitchQuestion()
    {
        if (_state?.Loaded is not { PlanSwitch: { } planSwitch } state || _texts is not { Strings: var strings }) return null;
        var next = string.Join(" · ", new[] { PlanName(planSwitch.Target, strings), planSwitch.Price }.Where(text => text is not null));
        return new PlanSwitchQuestion(
            strings.Get(planSwitch.Target == SubscriptionPlan.ANNUAL
                ? "subscription_details_confirm_switch_annual_title"
                : "subscription_details_confirm_switch_monthly_title"),
            string.Join(
                "\n",
                $"{strings.Get("subscription_details_now")}: {PlanName(state.Plan, strings)}",
                $"{strings.Get("subscription_details_new_plan")}: {next}",
                "",
                strings.Get("subscription_details_confirm_body_portal")),
            strings.Get("subscription_details_open_portal"),
            strings.Get("subscription_details_not_now"));
    }

    /// <summary>Null without a subscription to cancel.</summary>
    public CancellationQuestion? CancellationQuestion()
    {
        if (_state?.Loaded is not { } state || _texts is not { Strings: var strings } texts) return null;
        return new CancellationQuestion(
            strings.Get("subscription_details_cancel_title"),
            WithDate("subscription_details_cancel_body", state.ExpirationDate, texts),
            Perks,
            strings.Get("subscription_details_cancel_kept"),
            strings.Get("subscription_details_cancel_note_portal"),
            strings.Get("subscription_details_keep_pro"),
            strings.Get("subscription_details_cancel_in_portal"));
    }

    private void Draw()
    {
        if (_state is not { } state || _texts is not { } texts) return;
        string[] perks = [.. state.Perks.Select(perk => texts.Strings.Get(PerkText(perk)))];
        if (!perks.SequenceEqual(Perks)) Perks = perks;
        IsLoading = state.Content == SubscriptionContent.Loading;
        IsFree = state.Content == SubscriptionContent.Free;
        if (state.Loaded is { } loaded) DrawLoaded(loaded, texts);
        IsLoaded = state.Loaded is not null;
    }

    private void DrawLoaded(LoadedSubscriptionState state, AppTexts texts)
    {
        var strings = texts.Strings;
        var isGranted = state.Management == SubscriptionManagement.GRANTED;
        var isCanceled = !state.WillRenew && !isGranted;
        var isManagedHere = state.Management == SubscriptionManagement.PORTAL;
        CanAct = !state.IsOffline;
        CanCancel = isManagedHere && state.WillRenew;
        Title = strings.Get((isGranted, state.Plan) switch
        {
            (true, _) => "subscription_details_granted_title",
            (_, SubscriptionPlan.MONTHLY) => "subscription_details_plan_pro_monthly",
            (_, SubscriptionPlan.ANNUAL) => "subscription_details_plan_pro_annual",
            _ => "subscription_details_plan_pro",
        });
        Price = isGranted ? strings.Get("subscription_details_granted_price") : "";
        Status = strings.Get(isCanceled ? "subscription_details_canceled" : "subscription_details_active");
        SubscriptionFact[] facts = [.. FactsOf(state, isGranted, isCanceled, texts).Where(fact => fact.Value != "")];
        if (!facts.SequenceEqual(Facts)) Facts = facts;
        (Notice, Manage) = isManagedHere && isCanceled
            ? (WithDate("subscription_details_canceled_banner", state.ExpirationDate, texts), strings.Get("subscription_details_reactivate"))
            : ElsewhereOf(state.Management, strings);
        if (!state.HasManagePage) Manage = "";
        // One with nothing to do here has nothing to wait for.
        IsOffline = state.IsOffline && (isManagedHere || Manage != "");
        BilledBy = isManagedHere ? strings.Get("subscription_details_billed_by_website") : "";
        DrawSwitch(state.PlanSwitch, strings);
    }

    private void DrawSwitch(PlanSwitchState? planSwitch, AppStrings strings)
    {
        if (planSwitch is null)
        {
            SwitchTitle = "";
            return;
        }
        var isAnnual = planSwitch.Target == SubscriptionPlan.ANNUAL;
        SwitchSaving = planSwitch.SavingsPercent is { } percent ? strings.Get("subscription_details_save_percent", percent) : "";
        SwitchPrice = planSwitch.Price is { } price
            ? strings.Get(isAnnual ? "subscription_details_price_per_year" : "subscription_details_price_per_month", price)
            : "";
        Switch = strings.Get(isAnnual ? "subscription_details_switch_to_annual" : "subscription_details_switch_to_monthly");
        SwitchTitle = PlanName(planSwitch.Target, strings);
    }

    private static SubscriptionFact[] FactsOf(LoadedSubscriptionState state, bool isGranted, bool isCanceled, AppTexts texts)
    {
        var strings = texts.Strings;
        return
        [
            new(
                strings.Get(isGranted ? "subscription_details_valid_until"
                    : isCanceled ? "subscription_details_pro_until"
                    : "subscription_details_renews"),
                DateText(state.ExpirationDate, texts)),
            new(
                strings.Get("subscription_details_validity"),
                state.IsEndless ? strings.Get("subscription_details_no_end_date") : ""),
            new(
                strings.Get(isGranted ? "subscription_details_since" : "subscription_details_purchase_date"),
                DateText(state.PurchaseDate, texts)),
            new(strings.Get("subscription_details_origin"), state.Store switch
            {
                null => "",
                SubscriptionStore.PLAY_STORE => strings.Get("subscription_details_store_google_play"),
                SubscriptionStore.APP_STORE => strings.Get("subscription_details_store_app_store"),
                _ => strings.Get("subscription_details_store_web"),
            }),
        ];
    }

    private static (string Notice, string Manage) ElsewhereOf(SubscriptionManagement management, AppStrings strings) => management switch
    {
        SubscriptionManagement.GRANTED => (strings.Get("subscription_details_granted_banner"), ""),
        SubscriptionManagement.WEBSITE =>
            (strings.Get("subscription_details_website_banner"), strings.Get("subscription_details_manage_on_website")),
        SubscriptionManagement.GOOGLE_PLAY =>
            (strings.Get("subscription_details_google_play_banner"), strings.Get("subscription_details_open_google_play")),
        SubscriptionManagement.APP_STORE_ELSEWHERE or SubscriptionManagement.APP_STORE_OTHER_APP =>
            (strings.Get("subscription_details_app_store_elsewhere_banner"), ""),
        _ => ("", ""),
    };

    private static string PerkText(ProPerk perk) => perk switch
    {
        ProPerk.DAY_STUDY => "subscription_details_perk_day_study",
        ProPerk.CHAT => "subscription_details_perk_chat",
        ProPerk.LISTENING => "subscription_details_perk_listening",
        ProPerk.AD_FREE => "subscription_details_perk_ad_free",
        _ => throw new ArgumentOutOfRangeException(nameof(perk), perk, null),
    };

    private static string PlanName(SubscriptionPlan plan, AppStrings strings) =>
        strings.Get(plan == SubscriptionPlan.ANNUAL ? "subscription_details_annual_plan" : "subscription_details_monthly_plan");

    private static string DateText(DateOnly? date, AppTexts texts) => date is { } day ? texts.DateWithYear(day) : "";

    // Empty without the date it would end in.
    private static string WithDate(string name, DateOnly? date, AppTexts texts) =>
        date is { } day ? texts.Strings.Get(name, texts.DateWithYear(day)) : "";
}
