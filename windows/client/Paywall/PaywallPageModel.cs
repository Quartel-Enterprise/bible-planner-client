using System.Collections.ObjectModel;
using BiblePlanner.Client.App;
using BiblePlanner.Client.Localization;

namespace BiblePlanner.Client.Paywall;

/// <summary>Something Pro unlocks.</summary>
public sealed record PaywallFeatureModel(string Title, string Description);

/// <summary>What Pro unlocks and its plans: draws nothing, only turns the shared state into what the page binds to.</summary>
public sealed class PaywallPageModel(Func<object, Task> send) : Observable
{
    private readonly LeaveOnce _leave = new(send, PaywallEvents.Back, TimeProvider.System);
    private PaywallState? _state;
    private AppTexts? _texts;
    private bool _isLoading = true;
    private bool _isLoaded;
    private bool _canBuy;
    private bool _isWaiting;
    private bool _isRestoring;
    private string _error = "";
    private string _subscribe = "";
    private string _terms = "";
    private IReadOnlyList<PaywallFeatureModel> _features = [];

    public ObservableCollection<PaywallPlanModel> Plans { get; } = [];
    public IReadOnlyList<PaywallFeatureModel> Features { get => _features; private set => Set(ref _features, value); }
    public bool IsLoading { get => _isLoading; private set => Set(ref _isLoading, value); }
    public bool IsLoaded { get => _isLoaded; private set => Set(ref _isLoaded, value); }

    /// <summary>False while something is being bought or restored.</summary>
    public bool CanBuy { get => _canBuy; private set => Set(ref _canBuy, value); }

    /// <summary>Whether the payment is being made in the browser.</summary>
    public bool IsWaiting { get => _isWaiting; private set => Set(ref _isWaiting, value); }

    public bool IsRestoring { get => _isRestoring; private set => Set(ref _isRestoring, value); }

    /// <summary>Why there are no plans, empty when nothing failed.</summary>
    public string Error { get => _error; private set => Set(ref _error, value); }

    /// <summary>The button's text, with the price of the plan that is chosen.</summary>
    public string Subscribe { get => _subscribe; private set => Set(ref _subscribe, value); }

    /// <summary>When it renews, for how much and who takes the payment.</summary>
    public string Terms { get => _terms; private set => Set(ref _terms, value); }

    public void UpdateTexts(AppTexts texts)
    {
        _texts = texts;
        Draw();
    }

    public void Update(PaywallState state)
    {
        _state = state;
        Draw();
    }

    public Task SelectAsync(PaywallPlanModel plan) =>
        plan.IsSelected ? Task.CompletedTask : send(PaywallEvents.SelectPlan(plan.Type));

    public Task SubscribeAsync() => CanBuy ? send(PaywallEvents.Subscribe) : Task.CompletedTask;

    public Task ReopenCheckoutAsync() => send(PaywallEvents.ReopenCheckout);

    public Task RestoreAsync() => CanBuy ? send(PaywallEvents.Restore) : Task.CompletedTask;

    public Task RetryAsync() => send(PaywallEvents.Retry);

    public Task OpenLegalAsync(PaywallLegalLink link) => send(PaywallEvents.OpenLegal(link));

    public Task GoBackAsync() => _leave.LeaveAsync();

    private void Draw()
    {
        if (_state is not { } state || _texts is not { } texts) return;
        var strings = texts.Strings;
        IsLoading = state.Content == PaywallContent.Loading;
        Error = state.Content == PaywallContent.Failed ? strings.Get("paywall_error_message") : "";
        CanBuy = state is { Content: PaywallContent.Loaded, Operation: null };
        IsWaiting = state.Operation == PaywallOperation.PURCHASE;
        IsRestoring = state.Operation == PaywallOperation.RESTORE;
        Plans.Match([.. state.Plans.Select(plan => plan.Type)], plan => plan.Type, type => new PaywallPlanModel(type));
        foreach (var (model, plan) in Plans.Zip(state.Plans)) model.Update(plan, strings);
        PaywallFeatureModel[] features = [.. state.Features.Select(feature => FeatureOf(feature, state.MaxFreeNotes, strings))];
        // The same ones come again with every state.
        if (!features.SequenceEqual(Features)) Features = features;
        DrawPurchase(state, strings);
        IsLoaded = state.Content == PaywallContent.Loaded;
    }

    private void DrawPurchase(PaywallState state, AppStrings strings)
    {
        if (state.Plans.FirstOrDefault(plan => plan.IsSelected) is not { } selected)
        {
            (Subscribe, Terms) = (strings.Get("paywall_subscribe"), strings.Get("paywall_footer_payment_info", state.StoreName));
            return;
        }
        var unit = strings.Get(selected.Type == PaywallPlan.Annual ? "paywall_year" : "paywall_month");
        Subscribe = $"{strings.Get("paywall_subscribe")} · {selected.Price}/{unit}";
        Terms = strings.Get(
            "paywall_footer_terms",
            selected.Price,
            strings.Get(PaywallPlanModel.PeriodName(selected.Type)),
            state.StoreName);
    }

    private static PaywallFeatureModel FeatureOf(PaywallFeature feature, int? maxFreeNotes, AppStrings strings)
    {
        var name = feature switch
        {
            PaywallFeature.DayStudy => "ai_day_study",
            PaywallFeature.ChapterStudy => "ai_chapter_study",
            PaywallFeature.Chat => "ai_chat",
            PaywallFeature.ChapterListening => "chapter_listening",
            PaywallFeature.Episodes => "episodes",
            PaywallFeature.AdFree => "ad_free",
            PaywallFeature.UnlimitedNotes => "unlimited_notes",
            PaywallFeature.HighlightColors => "highlight_colors",
            _ => "share_image_style",
        };
        var description = $"paywall_feature_{name}_subtext";
        return new PaywallFeatureModel(
            strings.Get($"paywall_feature_{name}"),
            feature == PaywallFeature.UnlimitedNotes ? strings.Get(description, maxFreeNotes ?? 0) : strings.Get(description));
    }
}
