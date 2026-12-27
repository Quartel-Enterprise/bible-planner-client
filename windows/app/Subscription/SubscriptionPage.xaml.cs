using BiblePlanner.App.Dialogs;
using BiblePlanner.Client.App;
using BiblePlanner.Client.Subscription;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Controls;

namespace BiblePlanner.App.Subscription;

/// <summary>A Pro subscription: its plan and dates, and where it is changed and canceled.</summary>
public sealed partial class SubscriptionPage : UserControl, IRoutePage
{
    private readonly PageDialogs _own;

    public SubscriptionPage(Func<object, Task> send, DialogQueue dialogs, AppTexts texts)
    {
        _own = new PageDialogs(dialogs);
        Model = new SubscriptionPageModel(send);
        InitializeComponent();
        ApplyTexts(texts);
        Model.PropertyChanged += (_, change) =>
        {
            if (change.PropertyName == nameof(Model.Dialog)) FollowDialog();
        };
    }

    public SubscriptionPageModel Model { get; }

    public void ApplyTexts(AppTexts texts)
    {
        var strings = texts.Strings;
        AutomationProperties.SetName(LoadingRing, strings.Get("windows_loading"));
        PageTitle.Text = strings.Get("subscription_details_title");
        FreeKicker.Text = strings.Get("subscription_details_free_kicker");
        FreeTitle.Text = strings.Get("subscription_details_free_title");
        FreeSubtitle.Text = strings.Get("subscription_details_free_subtitle");
        SeeProButton.Content = strings.Get("subscription_details_see_pro");
        OfflineBar.Message = strings.Get("subscription_details_offline_banner");
        SwitchHeading.Text = strings.Get("subscription_details_change_plan");
        SwitchNote.Text = strings.Get("subscription_details_note_portal");
        ManageHeading.Text = strings.Get("subscription_details_manage_section");
        CancelButton.Content = strings.Get("subscription_details_cancel_subscription");
        Model.UpdateTexts(texts);
    }

    public void Leave() => _own.Close();

    public Task GoBackAsync() => Model.GoBackAsync();

    private void FollowDialog()
    {
        var planSwitch = Model.Dialog == SubscriptionDialog.CONFIRM_PLAN_SWITCH ? Model.PlanSwitchQuestion() : null;
        var cancellation = Model.Dialog == SubscriptionDialog.CONFIRM_CANCEL ? Model.CancellationQuestion() : null;
        _own.Follow(PageDialog.PlanSwitch, planSwitch is null ? null : () => new QuestionDialog(
            planSwitch.Title,
            planSwitch.Message,
            planSwitch.Confirm,
            planSwitch.Dismiss,
            () => _own.CloseThenAsync(PageDialog.PlanSwitch, Model.ConfirmSwitchAsync),
            () => _own.CloseThenAsync(PageDialog.PlanSwitch, Model.DismissDialogAsync)));
        _own.Follow(PageDialog.Cancellation, cancellation is null ? null : () => new CancellationDialog(
            cancellation,
            () => _own.CloseThenAsync(PageDialog.Cancellation, Model.KeepProAsync),
            () => _own.CloseThenAsync(PageDialog.Cancellation, Model.ConfirmCancelAsync),
            () => _own.CloseThenAsync(PageDialog.Cancellation, Model.DismissDialogAsync)));
    }

    private async void OnSeeProClick(object sender, RoutedEventArgs e) => await Model.SeeProAsync();

    private async void OnManageClick(object sender, RoutedEventArgs e) => await Model.ManageAsync();

    private async void OnSwitchClick(object sender, RoutedEventArgs e) => await Model.SwitchPlanAsync();

    private async void OnCancelClick(object sender, RoutedEventArgs e) => await Model.CancelAsync();
}
