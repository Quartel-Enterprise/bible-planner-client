using BiblePlanner.Client.Localization;

namespace BiblePlanner.Client.Paywall;

/// <summary>A plan to choose.</summary>
public sealed class PaywallPlanModel(PaywallPlan type) : Observable
{
    private string _title = "";
    private string _description = "";
    private string _price = "";
    private string _period = "";
    private string _saving = "";
    private string _name = "";
    private bool _isSelected;

    public PaywallPlan Type { get; } = type;
    public string Title { get => _title; private set => Set(ref _title, value); }
    public string Description { get => _description; private set => Set(ref _description, value); }
    public string Price { get => _price; private set => Set(ref _price, value); }
    public string Period { get => _period; private set => Set(ref _period, value); }

    /// <summary>What it saves, empty for nothing.</summary>
    public string Saving { get => _saving; private set => Set(ref _saving, value); }

    /// <summary>What a screen reader says for it.</summary>
    public string Name { get => _name; private set => Set(ref _name, value); }

    public bool IsSelected { get => _isSelected; private set => Set(ref _isSelected, value); }

    internal void Update(PaywallPlanState state, AppStrings strings)
    {
        var plan = Type == PaywallPlan.Annual ? "annual" : "monthly";
        Title = strings.Get($"paywall_plan_{plan}");
        Description = strings.Get($"paywall_plan_{plan}_description");
        Price = state.Price;
        Period = strings.Get(PeriodName(Type));
        Saving = state.SavePercentage is > 0 and var percent ? strings.Get("paywall_save_percent", percent) : "";
        Name = string.Join(", ", new[] { Title, Saving, $"{Price} {Period}", Description }.Where(text => text != ""));
        IsSelected = state.IsSelected;
    }

    internal static string PeriodName(PaywallPlan plan) => plan == PaywallPlan.Annual ? "paywall_per_year" : "paywall_per_month";
}
