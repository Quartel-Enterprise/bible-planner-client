using BiblePlanner.Client.Subscription;
using Xunit;

namespace BiblePlanner.Client.Tests;

public sealed class SubscriptionPageModelTests
{
    private static readonly LoadedSubscriptionState Monthly = new(
        SubscriptionPlan.MONTHLY,
        new DateOnly(2026, 12, 1),
        new DateOnly(2027, 1, 1),
        IsEndless: false,
        WillRenew: true,
        SubscriptionStore.WEB,
        SubscriptionManagement.PORTAL,
        HasManagePage: true,
        new PlanSwitchState(SubscriptionPlan.ANNUAL, "$29.99", 37),
        IsOffline: false,
        Dialog: null);

    private static readonly ProPerk[] AllPerks = Enum.GetValues<ProPerk>();

    private readonly Recorder _shared = new();
    private readonly SubscriptionPageModel _model;

    public SubscriptionPageModelTests()
    {
        _model = new SubscriptionPageModel(_shared.SendAsync);
        _model.UpdateTexts(Recorder.Texts());
    }

    [Fact]
    public void Says_the_plan_its_dates_and_the_other_plan()
    {
        Show(Monthly);

        Assert.Equal(("Pro / Monthly Plan", "", "Active"), (_model.Title, _model.Price, _model.Status));
        Assert.Equal(
            [new("Renews", "Jan 1, 2027"), new("Purchase Date", "Dec 1, 2026"), new("Origin", "Website")],
            _model.Facts);
        Assert.Equal(("", "", "Billed by the website."), (_model.Notice, _model.Manage, _model.BilledBy));
        Assert.Equal(
            ("Annual plan", "SAVE 37%", "$29.99 per year", "Switch to annual"),
            (_model.SwitchTitle, _model.SwitchSaving, _model.SwitchPrice, _model.Switch));
        Assert.Equal((true, true, false), (_model.CanAct, _model.CanCancel, _model.IsOffline));
    }

    [Fact]
    public void Offers_to_reactivate_a_canceled_one()
    {
        Show(Monthly with { WillRenew = false, PlanSwitch = null });

        Assert.Equal(("Canceled", "Reactivate subscription"), (_model.Status, _model.Manage));
        Assert.Equal("Your subscription won't renew. You stay Pro until Jan 1, 2027.", _model.Notice);
        Assert.Equal(new SubscriptionFact("Pro until", "Jan 1, 2027"), _model.Facts[0]);
        Assert.Equal(("", false), (_model.SwitchTitle, _model.CanCancel));
    }

    [Theory]
    [InlineData(SubscriptionManagement.GOOGLE_PLAY, SubscriptionStore.PLAY_STORE, true, "Open Google Play", "Google Play")]
    [InlineData(SubscriptionManagement.WEBSITE, SubscriptionStore.WEB, true, "Manage on the website", "Website")]
    [InlineData(SubscriptionManagement.WEBSITE, SubscriptionStore.WEB, false, "", "Website")]
    [InlineData(SubscriptionManagement.APP_STORE_ELSEWHERE, SubscriptionStore.APP_STORE, false, "", "App Store")]
    public void Says_where_one_bought_elsewhere_is_managed(
        SubscriptionManagement management,
        SubscriptionStore store,
        bool hasPage,
        string manage,
        string origin)
    {
        Show(Monthly with { Management = management, Store = store, HasManagePage = hasPage, PlanSwitch = null });

        Assert.StartsWith("You subscribed on", _model.Notice, StringComparison.Ordinal);
        Assert.Equal((manage, false, ""), (_model.Manage, _model.CanCancel, _model.BilledBy));
        Assert.Equal(origin, _model.Facts[^1].Value);
    }

    [Fact]
    public void Charges_nothing_for_one_that_was_granted()
    {
        Show(Monthly with
        {
            Management = SubscriptionManagement.GRANTED,
            Store = null,
            PurchaseDate = null,
            HasManagePage = false,
            WillRenew = false,
            PlanSwitch = null,
            IsOffline = true,
        });

        Assert.Equal(("Pro · Granted access", "No charge", "Active"), (_model.Title, _model.Price, _model.Status));
        Assert.Equal([new SubscriptionFact("Valid until", "Jan 1, 2027")], _model.Facts);
        Assert.Equal((false, false, ""), (_model.IsOffline, _model.CanCancel, _model.Manage));
    }

    [Fact]
    public void Says_that_one_granted_for_life_has_no_end()
    {
        Show(Monthly with
        {
            Management = SubscriptionManagement.GRANTED,
            Store = null,
            PurchaseDate = null,
            ExpirationDate = null,
            IsEndless = true,
        });

        Assert.Equal([new SubscriptionFact("Validity", "No end date")], _model.Facts);
    }

    [Fact]
    public void Waits_for_a_connection_to_change_anything()
    {
        Show(Monthly with { IsOffline = true });

        Assert.Equal((true, false), (_model.IsOffline, _model.CanAct));
    }

    [Fact]
    public void Says_nothing_of_the_connection_when_there_is_nothing_to_do()
    {
        Show(Monthly with { Management = SubscriptionManagement.APP_STORE_ELSEWHERE, HasManagePage = false, IsOffline = true });
        Assert.False(_model.IsOffline);

        Show(Monthly with { Management = SubscriptionManagement.GOOGLE_PLAY, IsOffline = true });
        Assert.True(_model.IsOffline);
    }

    [Fact]
    public void Leaves_out_what_would_end_in_a_date_it_doesnt_have()
    {
        Show(Monthly with { WillRenew = false, ExpirationDate = null });

        Assert.Equal(("", "Reactivate subscription"), (_model.Notice, _model.Manage));
        Assert.Equal("", _model.CancellationQuestion()!.Message);
    }

    [Fact]
    public void Tells_an_account_without_one_from_one_that_loads()
    {
        _model.Update(new SubscriptionState(SubscriptionContent.Loading, null, []));
        Assert.Equal((true, false, false), (_model.IsLoading, _model.IsFree, _model.IsLoaded));

        Show(Monthly);
        _model.Update(new SubscriptionState(SubscriptionContent.Free, null, AllPerks));
        Assert.Equal((false, true, false), (_model.IsLoading, _model.IsFree, _model.IsLoaded));
    }

    [Fact]
    public void Lists_only_what_Pro_gives_here()
    {
        _model.Update(new SubscriptionState(SubscriptionContent.Free, null, [ProPerk.DAY_STUDY, ProPerk.CHAT, ProPerk.LISTENING]));
        Assert.Equal(["Unlimited AI day study", "Unlimited AI chat", "Unlimited chapter listening"], _model.Perks);

        _model.Update(new SubscriptionState(SubscriptionContent.Free, null, AllPerks));
        Assert.Equal("No ads", _model.Perks[^1]);
    }

    [Fact]
    public void Asks_before_it_changes_or_cancels()
    {
        var asked = new List<SubscriptionDialog?>();
        _model.PropertyChanged += (_, change) =>
        {
            if (change.PropertyName == nameof(_model.Dialog)) asked.Add(_model.Dialog);
        };
        Show(Monthly with { Dialog = SubscriptionDialog.CONFIRM_PLAN_SWITCH });
        Show(Monthly with { Dialog = SubscriptionDialog.CONFIRM_PLAN_SWITCH });
        Show(Monthly);
        Show(Monthly with { Dialog = SubscriptionDialog.CONFIRM_CANCEL });
        Assert.Equal([SubscriptionDialog.CONFIRM_PLAN_SWITCH, null, SubscriptionDialog.CONFIRM_CANCEL], asked);

        var planSwitch = _model.PlanSwitchQuestion()!;
        Assert.Equal(("Switch to the annual plan?", "Open portal", "Not now"), (planSwitch.Title, planSwitch.Confirm, planSwitch.Dismiss));
        Assert.StartsWith("Now: Monthly plan\nNew plan: Annual plan · $29.99\n", planSwitch.Message, StringComparison.Ordinal);
        var cancellation = _model.CancellationQuestion()!;
        Assert.Equal("You stay Pro until Jan 1, 2027. After that, you lose:", cancellation.Message);
        Assert.Equal(_model.Perks, cancellation.Lost);
    }

    [Theory]
    [InlineData("en")]
    [InlineData("pt-BR")]
    [InlineData("es")]
    public void Has_every_text_in_every_language(string locale)
    {
        _model.UpdateTexts(Recorder.Texts(locale));
        foreach (var management in Enum.GetValues<SubscriptionManagement>()) Show(Monthly with { Management = management });
        Show(Monthly with { Plan = SubscriptionPlan.ANNUAL, PlanSwitch = new(SubscriptionPlan.MONTHLY, null, null) });
        Show(Monthly with { Plan = SubscriptionPlan.UNKNOWN, WillRenew = false });

        Assert.NotNull(_model.PlanSwitchQuestion());
        Assert.NotNull(_model.CancellationQuestion());
    }

    private void Show(LoadedSubscriptionState state) => _model.Update(new SubscriptionState(SubscriptionContent.Loaded, state, AllPerks));
}
