using BiblePlanner.Client.App;
using BiblePlanner.Client.Paywall;
using Xunit;

namespace BiblePlanner.Client.Tests;

public sealed class PaywallPageModelTests
{
    private static readonly PaywallPlanState Annual = new(PaywallPlan.Annual, "$29.99", 37, IsSelected: true);
    private static readonly PaywallPlanState Monthly = new(PaywallPlan.Monthly, "$3.99", null, IsSelected: false);

    private static readonly PaywallState Loaded = new(
        PaywallContent.Loaded,
        [Annual, Monthly],
        [PaywallFeature.Chat, PaywallFeature.UnlimitedNotes],
        MaxFreeNotes: 3,
        Operation: null,
        "Stripe");

    private readonly Recorder _shared = new();
    private readonly PaywallPageModel _model;

    public PaywallPageModelTests()
    {
        _model = new PaywallPageModel(_shared.SendAsync);
        _model.UpdateTexts(Recorder.Texts());
    }

    [Fact]
    public void Says_what_each_plan_costs_and_what_pro_unlocks()
    {
        _model.Update(Loaded);

        Assert.Equal((false, true, "", true), (_model.IsLoading, _model.IsLoaded, _model.Error, _model.CanBuy));
        Assert.Equal(
            ["Annual, SAVE 37%, $29.99 per year, Billed annually", "Monthly, $3.99 per month, Flexible, cancel anytime"],
            _model.Plans.Select(plan => plan.Name));
        Assert.Equal([true, false], _model.Plans.Select(plan => plan.IsSelected));
        Assert.Equal(["", "Free plan limited to 3 notes."], [_model.Plans[1].Saving, _model.Features[1].Description]);
        Assert.Equal("Subscribe · $29.99/year", _model.Subscribe);
        Assert.Equal("Renews automatically at $29.99 per year until you cancel. Secure payment via Stripe.", _model.Terms);
    }

    [Fact]
    public async Task Follows_the_plan_that_is_chosen()
    {
        _model.Update(Loaded);
        var (annual, monthly) = (_model.Plans[0], _model.Plans[1]);
        await _model.SelectAsync(annual);
        await _model.SelectAsync(monthly);
        Assert.Equal(["""{"type":"selectPlan","plan":"Monthly"}"""], _shared.Sent);

        _model.Update(Loaded with { Plans = [Annual with { IsSelected = false }, Monthly with { IsSelected = true }] });

        Assert.Equal([annual, monthly], _model.Plans);
        Assert.Equal((false, true, "Subscribe · $3.99/month"), (annual.IsSelected, monthly.IsSelected, _model.Subscribe));
    }

    [Theory]
    [InlineData(PaywallOperation.PURCHASE, true, false)]
    [InlineData(PaywallOperation.RESTORE, false, true)]
    public async Task Buys_only_one_thing_at_a_time(PaywallOperation operation, bool isWaiting, bool isRestoring)
    {
        _model.Update(Loaded with { Operation = operation });
        await _model.SubscribeAsync();
        await _model.RestoreAsync();

        Assert.Equal((false, isWaiting, isRestoring), (_model.CanBuy, _model.IsWaiting, _model.IsRestoring));
        Assert.Empty(_shared.Sent);

        _model.Update(Loaded);
        await _model.SubscribeAsync();
        await _model.RestoreAsync();
        Assert.Equal(["""{"type":"subscribe"}""", """{"type":"restore"}"""], _shared.Sent);
    }

    [Fact]
    public async Task Offers_another_try_when_the_plans_dont_load()
    {
        _model.Update(new PaywallState(PaywallContent.Failed, [], [], null, null, ""));
        await _model.SubscribeAsync();
        await _model.RetryAsync();

        Assert.Equal((false, false, false), (_model.IsLoading, _model.IsLoaded, _model.CanBuy));
        Assert.Equal("Unable to load subscription options.", _model.Error);
        Assert.Equal(["""{"type":"retry"}"""], _shared.Sent);
    }

    [Theory]
    [InlineData(PaywallError.PURCHASE_CANCELLED, NoticeKind.Information)]
    [InlineData(PaywallError.PAYMENT_PENDING, NoticeKind.Information)]
    [InlineData(PaywallError.BROWSER_CHECKOUT_NOT_CONFIRMED, NoticeKind.Information)]
    [InlineData(PaywallError.NETWORK, NoticeKind.Error)]
    [InlineData(PaywallError.RESTORE_PURCHASE_FAILED, NoticeKind.Error)]
    [InlineData(PaywallError.UNKNOWN, NoticeKind.Error)]
    public void Shows_as_an_error_only_what_went_wrong(PaywallError error, NoticeKind kind) =>
        Assert.Equal(kind, new PaywallAction("showError", Error: error).ToNotice(Recorder.Texts().Strings)?.Kind);

    [Theory]
    [InlineData("en")]
    [InlineData("pt-BR")]
    [InlineData("es")]
    public void Has_every_text_in_every_language(string locale)
    {
        var strings = Recorder.Texts(locale).Strings;
        _model.UpdateTexts(Recorder.Texts(locale));
        _model.Update(Loaded with { Features = Enum.GetValues<PaywallFeature>() });

        Assert.Equal(Enum.GetValues<PaywallFeature>().Length, _model.Features.Select(feature => feature.Title).Distinct().Count());
        var errors = Enum.GetValues<PaywallError>().Select(error => new PaywallAction("showError", Error: error, StoreName: "Stripe").ToNotice(strings)?.Text).ToArray();
        Assert.Equal(errors.Length, errors.Distinct().Count());
        Assert.Contains(errors, error => error!.Contains("Stripe", StringComparison.Ordinal));
        Assert.Null(new PaywallAction("openLink", Url: "https://example.com").ToNotice(strings));
        foreach (var name in new[] { "windows_checkout_waiting", "windows_checkout_reopen", "congrats_title", "congrats_message", "congrats_button" })
            Assert.NotEqual("", strings.Get(name));
    }
}
