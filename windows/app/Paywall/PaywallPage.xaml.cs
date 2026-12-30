using BiblePlanner.Client.App;
using BiblePlanner.Client.Localization;
using BiblePlanner.Client.Paywall;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Controls;

namespace BiblePlanner.App.Paywall;

/// <summary>What Pro unlocks and its plans, paid for in the browser.</summary>
public sealed partial class PaywallPage : UserControl, IRoutePage
{
    private const double SideWidth = 420;
    private const double TwoColumnsWidth = 860;
    private readonly Action<AppNotice> _showNotice;
    private AppStrings _strings;

    public PaywallPage(Func<object, Task> send, Action<AppNotice> showNotice, AppTexts texts)
    {
        (_showNotice, _strings) = (showNotice, texts.Strings);
        Model = new PaywallPageModel(send);
        InitializeComponent();
        ApplyTexts(texts);
        Model.PropertyChanged += (_, change) =>
        {
            if (change.PropertyName is nameof(Model.IsRestoring)) ShowRestore();
            // Its button goes with the wait, and the focus it had would fall to the top of the page.
            if (change.PropertyName is nameof(Model.IsWaiting) && !Model.IsWaiting && FocusWithin.Find(ReopenButton) is not null)
                SubscribeButton.Focus(FocusState.Programmatic);
        };
    }

    public PaywallPageModel Model { get; }

    public void ApplyTexts(AppTexts texts)
    {
        var strings = _strings = texts.Strings;
        AutomationProperties.SetName(LoadingRing, strings.Get("windows_loading"));
        PageTitle.Text = $"{strings.Get("paywall_title_part_1")} {strings.Get("paywall_title_part_2")}";
        PageSubtitle.Text = strings.Get("paywall_subtitle");
        RetryButton.Content = strings.Get("paywall_retry");
        PlansTitle.Text = strings.Get("paywall_choose_your_plan");
        FeaturesTitle.Text = strings.Get("paywall_what_you_unlock");
        WaitingText.Text = strings.Get("windows_checkout_waiting");
        ReopenButton.Content = strings.Get("windows_checkout_reopen");
        RestoreButton.Content = strings.Get("paywall_restore_purchase");
        TermsButton.Content = strings.Get("paywall_terms_of_service");
        PrivacyButton.Content = strings.Get("paywall_privacy_policy");
        ShowRestore();
        Model.UpdateTexts(texts);
    }

    public async void Handle(PaywallAction action)
    {
        if (action.Url is { } url) await Browser.OpenAsync(url);
        if (action.ToNotice(_strings) is { } notice) _showNotice(notice);
    }

    public void Leave()
    {
    }

    public Task GoBackAsync() => Model.GoBackAsync();

    private void ShowRestore() =>
        RestoreQuestion.Text = _strings.Get(Model.IsRestoring ? "paywall_restoring_purchase" : "paywall_already_subscribed");

    // An AdaptiveTrigger measures the window, which the menu beside the page takes from.
    private void OnSizeChanged(object sender, SizeChangedEventArgs e)
    {
        var isWide = e.NewSize.Width >= TwoColumnsWidth;
        SideColumn.Width = new GridLength(isWide ? SideWidth : 0);
        Columns.ColumnSpacing = isWide ? 48 : 0;
        Grid.SetColumn(PurchaseCard, isWide ? 1 : 0);
        Grid.SetRow(PurchaseCard, isWide ? 0 : 1);
        Grid.SetRowSpan(PurchaseCard, isWide ? 3 : 1);
        Grid.SetRow(FeatureList, isWide ? 1 : 2);
        Grid.SetRowSpan(FeatureList, isWide ? 2 : 1);
    }

    // Not its click, which the keyboard may do without. The one the shared code chose is checked before it has its plan.
    private async void OnPlanChecked(object sender, RoutedEventArgs e)
    {
        if (((RadioButton)sender).Tag is PaywallPlanModel plan) await Model.SelectAsync(plan);
    }

    private async void OnSubscribeClick(object sender, RoutedEventArgs e) => await Model.SubscribeAsync();

    private async void OnReopenClick(object sender, RoutedEventArgs e) => await Model.ReopenCheckoutAsync();

    private async void OnRestoreClick(object sender, RoutedEventArgs e) => await Model.RestoreAsync();

    private async void OnRetryClick(object sender, RoutedEventArgs e) => await Model.RetryAsync();

    private async void OnTermsClick(object sender, RoutedEventArgs e) =>
        await Model.OpenLegalAsync(PaywallLegalLink.TERMS_OF_SERVICE);

    private async void OnPrivacyClick(object sender, RoutedEventArgs e) =>
        await Model.OpenLegalAsync(PaywallLegalLink.PRIVACY_POLICY);
}
