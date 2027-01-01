using BiblePlanner.Client.Account;
using BiblePlanner.Client.Help;
using BiblePlanner.Client.Legal;
using BiblePlanner.Client.ReleaseNotes;
using Xunit;

namespace BiblePlanner.Client.Tests;

public sealed class HelpModelTests
{
    private static readonly ReleaseNotesState Notes = new(
        ReleaseNotesContent.Loaded,
        [ReleaseNotesTab.PAST_VERSIONS, ReleaseNotesTab.LATEST, ReleaseNotesTab.UPCOMING],
        ReleaseNotesTab.LATEST,
        [new ReleaseState("2.18.0", ReleaseType.LATEST, new RelativeTimeState(RelativeTimeKind.Yesterday, null, null), true, ["A change"])]);

    private static readonly LegalState Policy = new(
        LegalPageKind.PRIVACY_POLICY,
        "Privacy Policy of the site",
        new DateOnly(2026, 11, 5),
        [new LegalBlockState(LegalBlockKind.Paragraph, [new LegalSpanState("A text", false, null)], [], [], [])],
        Focus: 0,
        HasFailed: false);

    private readonly Recorder _shared = new();
    private readonly ReleaseNotesPageModel _notes;
    private readonly LegalPageModel _legal;

    public HelpModelTests()
    {
        _notes = new ReleaseNotesPageModel(_shared.SendAsync);
        _notes.UpdateTexts(Recorder.Texts());
        _legal = new LegalPageModel(_shared.SendAsync);
        _legal.UpdateTexts(Recorder.Texts());
    }

    [Fact]
    public void Lists_what_changed_in_the_latest_version()
    {
        _notes.Update(Notes);

        Assert.Equal((false, "", 1), (_notes.IsLoading, _notes.Notice, _notes.TabIndex));
        Assert.Equal(["Past Versions", "Latest Update", "Future Versions"], _notes.Tabs);
        var release = Assert.Single(_notes.Releases);
        Assert.Equal(("2.18.0", "Yesterday", "LATEST"), (release.Version, release.Date, release.Tag));
        Assert.Equal("Open on GitHub, 2.18.0", release.OpenName);
        Assert.Equal(["A change"], release.Changes);
    }

    [Theory]
    [InlineData(ReleaseType.UPCOMING, false, "NOT AVAILABLE YET", "")]
    [InlineData(ReleaseType.PAST, true, "", "Open on GitHub, 3.0.0")]
    public void Opens_only_a_version_that_has_a_page(ReleaseType type, bool hasPage, string tag, string openName)
    {
        _notes.Update(Notes with { Releases = [new ReleaseState("3.0.0", type, null, hasPage, [])] });

        var release = Assert.Single(_notes.Releases);
        Assert.Equal((tag, "", openName), (release.Tag, release.Date, release.OpenName));
    }

    [Fact]
    public void Says_that_the_versions_failed_to_load()
    {
        _notes.Update(new ReleaseNotesState(ReleaseNotesContent.Loading, [], null, []));
        Assert.Equal((true, "", -1), (_notes.IsLoading, _notes.Notice, _notes.TabIndex));

        _notes.Update(new ReleaseNotesState(ReleaseNotesContent.Failed, [], null, []));
        Assert.Equal((false, "Failed to load release notes. Please try again later."), (_notes.IsLoading, _notes.Notice));
    }

    [Fact]
    public void Says_it_is_the_first_version_while_no_other_came_out()
    {
        _notes.Update(new ReleaseNotesState(ReleaseNotesContent.FirstVersion, [], null, []));

        Assert.Equal(
            (false, "This is the first version of Bible Planner for Windows. What changes in the next ones will show here."),
            (_notes.IsLoading, _notes.Notice));
        Assert.Empty(_notes.Tabs);
        Assert.Empty(_notes.Releases);
    }

    [Fact]
    public void Says_nothing_changed_when_the_later_versions_have_no_notes()
    {
        _notes.Update(new ReleaseNotesState(ReleaseNotesContent.Empty, [], null, []));

        Assert.Equal("Nothing has changed in Bible Planner for Windows since its first version.", _notes.Notice);
    }

    [Fact]
    public async Task Keeps_the_tab_picked_until_its_versions_come()
    {
        _notes.Update(Notes);

        await _notes.SelectTabAsync(0);
        await _notes.SelectTabAsync(2);
        _notes.Update(Notes with { Tab = ReleaseNotesTab.PAST_VERSIONS });
        Assert.Equal(2, _notes.TabIndex);

        _notes.Update(Notes with { Tab = ReleaseNotesTab.UPCOMING });
        _notes.Update(Notes);
        Assert.Equal(1, _notes.TabIndex);
    }

    [Fact]
    public async Task Leaves_a_tab_that_went_away()
    {
        _notes.Update(Notes);
        await _notes.SelectTabAsync(2);

        _notes.Update(Notes with { Tabs = [ReleaseNotesTab.PAST_VERSIONS, ReleaseNotesTab.LATEST] });

        Assert.Equal(1, _notes.TabIndex);
    }

    [Fact]
    public async Task Sends_what_is_opened_from_the_versions()
    {
        _notes.Update(Notes);

        await _notes.SelectTabAsync(-1);
        await _notes.SelectTabAsync(1);
        await _notes.SelectTabAsync(2);
        await _notes.OpenAsync(_notes.Releases[0]);
        await _notes.OpenAllAsync();

        Assert.Equal(
            ["""{"type":"selectTab","tab":"UPCOMING"}""", """{"type":"openRelease","version":"2.18.0"}""", """{"type":"openAll"}"""],
            _shared.Sent);
    }

    [Fact]
    public void Shows_a_legal_text_once_the_device_has_it()
    {
        _legal.Update(Policy with { Title = null, Updated = null, Blocks = [], Focus = null });
        Assert.Equal(("Privacy Policy", "", true), (_legal.Title, _legal.Updated, _legal.IsLoading));

        _legal.Update(Policy);

        Assert.Equal(("Privacy Policy of the site", "Last updated: Nov 5, 2026", false), (_legal.Title, _legal.Updated, _legal.IsLoading));
        Assert.Equal((0, Policy.Blocks), (_legal.Focus, _legal.Blocks));
    }

    [Fact]
    public void Keeps_the_drawn_legal_text_when_the_same_one_comes_again()
    {
        _legal.Update(Policy);
        var changes = new List<string?>();
        _legal.PropertyChanged += (_, change) => changes.Add(change.PropertyName);

        _legal.Update(Policy with { Blocks = [.. Policy.Blocks.Select(block => block with { Text = [.. block.Text] })] });
        Assert.DoesNotContain(nameof(LegalPageModel.Blocks), changes);
        Assert.Same(Policy.Blocks, _legal.Blocks);

        _legal.Update(Policy with { Blocks = [Policy.Blocks[0] with { Text = [new LegalSpanState("Another text", false, null)] }] });
        Assert.Contains(nameof(LegalPageModel.Blocks), changes);
    }

    [Fact]
    public async Task Offers_to_try_again_without_a_legal_text()
    {
        _legal.Update(new LegalState(LegalPageKind.TERMS_OF_SERVICE, null, null, [], null, HasFailed: true));
        Assert.Equal(("Terms of Service", true, false), (_legal.Title, _legal.HasFailed, _legal.IsLoading));

        await _legal.RetryAsync();
        await _legal.OpenLinkAsync(new LegalLinkState(null, null, "keep"));

        Assert.Equal(
            ["""{"type":"retry"}""", """{"type":"openLink","link":{"url":null,"page":null,"anchor":"keep"}}"""],
            _shared.Sent);
    }

    [Theory]
    [InlineData("pt-BR", "ana@example.com", true, "Portuguese (Brazil)", "ana@example.com", "Pro")]
    [InlineData(null, null, null, "", "Not connected", "")]
    [InlineData("en", null, false, "English", "Not connected", "Free")]
    public void Says_what_goes_in_the_message_to_support(
        string? locale,
        string? email,
        bool? isPro,
        string language,
        string account,
        string subscription)
    {
        var details = new SupportState("support@example.com", "2.18.0", locale, email, isPro, HasWhatsApp: false).Details(Recorder.Texts());

        Assert.Equal(["App version", "Platform", "Language", "Account", "Subscription"], details.Select(detail => detail.Name));
        Assert.Equal(["2.18.0", "Windows", language, account, subscription], details.Select(detail => detail.Value));
    }

    [Fact]
    public void Says_that_only_the_email_has_the_account_when_support_is_on_WhatsApp_too()
    {
        var details = new SupportState("support@example.com", "2.18.0", "en", null, false, HasWhatsApp: true).Details(Recorder.Texts());

        Assert.Equal(["App version", "Platform", "Language", "Account (email only)", "Subscription"], details.Select(detail => detail.Name));
    }

    [Theory]
    [InlineData("k7m 2qd", "", "K7M2QD")]
    // The two of WatchCodeTest, the shared rule's own.
    [InlineData("K7M2QDA", "K7M2QD", "K7M2QD")]
    [InlineData("K7M2QDabc 123", "K7M2QD", "ABC123")]
    [InlineData("K7M2Q", "K7M2QD", "K7M2Q")]
    [InlineData("ß-7é", "", "7")]
    public void Reads_the_code_of_a_watch(string text, string previous, string code) =>
        Assert.Equal(code, WatchCode.Read(text, previous));

    [Theory]
    [InlineData(WatchStatus.TYPING, null)]
    [InlineData(WatchStatus.CONNECTED, null)]
    [InlineData(WatchStatus.SENDING, "Connecting")]
    [InlineData(WatchStatus.INVALID_CODE, "Wrong or expired code. Check the code on your watch.")]
    [InlineData(WatchStatus.TOO_MANY_ATTEMPTS, "Too many attempts. Wait a few minutes and try again.")]
    [InlineData(WatchStatus.ACCOUNT_WITHOUT_EMAIL, "Your account has no email, so it can’t be connected to a watch.")]
    [InlineData(WatchStatus.FAILED, "Couldn’t connect your watch. Try again.")]
    [InlineData(WatchStatus.OFFLINE, "No internet. Connect to continue.")]
    public void Says_how_the_code_of_a_watch_goes(WatchStatus status, string? message)
    {
        var name = new WatchState("K7M2QD", status, true, false).MessageName;

        Assert.Equal(message, name is null ? null : Recorder.Texts().Strings.Get(name));
    }
}
