using BiblePlanner.Client.App;
using BiblePlanner.Client.Connection;
using BiblePlanner.Client.Profile;
using BiblePlanner.Client.Store;
using BiblePlanner.Client.SignIn;
using Xunit;

namespace BiblePlanner.Client.Tests;

public sealed class ProfileModelTests
{
    private static readonly ProfileState Loaded = new(
        new AccountState(AccountStatus.LoggedOut, null, null, null),
        CanBecomePro: true,
        IsPro: false,
        CanDonate: true,
        new AnnotationsSummaryState(2, 1, 0, []),
        AppTheme.DARK,
        "pt-BR",
        "A version",
        DownloadProgress: null,
        new DateOnly(2026, 1, 5),
        new DateOnly(2026, 12, 26),
        new ReminderSummaryState(true, new TimeOnly(8, 30)),
        StudySuggestionSummary.Banner,
        HasInstagram: true,
        "2.17.0",
        IsCheckingForUpdate: false,
        ConnectionTrouble: null);

    private readonly Recorder _shared = new();
    private readonly ProfileModel _model;

    public ProfileModelTests()
    {
        _model = new ProfileModel(_shared.SendAsync);
        _model.UpdateTexts(Recorder.Texts());
    }

    [Fact]
    public void Says_what_each_row_is_set_to()
    {
        _model.Update(Loaded);

        Assert.Equal(("2 highlights · 1 saved · 0 notes", ""), (_model.Annotations, _model.OtherVersions));
        Assert.Equal("Enabled · discreet banner", _model.StudySuggestion);
        Assert.Equal(("Dark", "Portuguese (Brazil)", "A version"), (_model.Theme, _model.Language, _model.BibleVersion));
        Assert.Equal(("Jan 5, 2026", "Version 2.17.0", true), (_model.StartDate, _model.Version, _model.HasInstagram));
        Assert.Equal((true, false, true), (_model.CanBecomePro, _model.IsPro, _model.CanDonate));
        _model.Update(Loaded with { CanBecomePro = false, IsPro = true, CanDonate = false });
        Assert.Equal((false, true, false), (_model.CanBecomePro, _model.IsPro, _model.CanDonate));
    }

    [Fact]
    public async Task Names_the_trouble_under_its_row_while_there_is_one()
    {
        _model.Update(Loaded with { ConnectionTrouble = ConnectionCause.Server });
        Assert.Equal("Our server is having trouble", _model.ConnectionTrouble);
        await _model.OpenAsync(ProfileItem.Connection);

        _model.Update(Loaded);

        Assert.Equal("", _model.ConnectionTrouble);
        Assert.Equal(["""{"type":"open","item":"Connection"}"""], _shared.Sent);
    }

    [Fact]
    public void Says_the_version_running_and_what_is_being_done_about_a_newer_one()
    {
        _model.Update(Loaded);
        Assert.Equal(("Version 2.17.0", false), (_model.UpdateStatus, _model.IsBusyWithUpdate));

        _model.Update(Loaded with { IsCheckingForUpdate = true });
        Assert.Equal(("Checking\u2026", true), (_model.UpdateStatus, _model.IsBusyWithUpdate));

        _model.Update(Loaded);
        _model.UpdateStep = StoreUpdateStep.Downloading;
        Assert.Equal(("Downloading update\u2026", true), (_model.UpdateStatus, _model.IsBusyWithUpdate));

        _model.UpdateStep = StoreUpdateStep.Waiting;
        Assert.Equal(("Downloaded. It installs once nothing is playing or being generated.", true), (_model.UpdateStatus, _model.IsBusyWithUpdate));

        _model.UpdateStep = StoreUpdateStep.None;
        Assert.Equal(("Version 2.17.0", false), (_model.UpdateStatus, _model.IsBusyWithUpdate));
    }

    [Fact]
    public async Task Checks_for_an_update_only_once_at_a_time()
    {
        _model.Update(Loaded with { IsCheckingForUpdate = true });
        await _model.OpenAsync(ProfileItem.CheckForUpdate);
        Assert.Empty(_shared.Sent);

        // The other rows still open.
        await _model.OpenAsync(ProfileItem.Theme);
        _model.Update(Loaded);
        await _model.OpenAsync(ProfileItem.CheckForUpdate);
        Assert.Equal(
            ["""{"type":"open","item":"Theme"}""", """{"type":"open","item":"CheckForUpdate"}"""],
            _shared.Sent);
    }

    [Fact]
    public void Says_when_it_reminds_of_the_reading()
    {
        _model.Update(Loaded);
        // The space before AM is a narrow one on some systems.
        Assert.Matches(@"^Every day at 8:30[ \u202F]AM$", _model.ReadingReminder);

        _model.Update(Loaded with { ReadingReminder = new ReminderSummaryState(false, new TimeOnly(8, 30)) });
        Assert.Equal("Off", _model.ReadingReminder);

        _model.Update(Loaded with { ReadingReminder = null });
        Assert.Equal("", _model.ReadingReminder);
    }

    [Fact]
    public void Leaves_a_row_that_loads_without_a_subtitle()
    {
        _model.Update(Loaded with { Annotations = null, Theme = null, Locale = null, BibleVersion = null, StartDate = null });

        Assert.Equal(
            ("", "", "", "", "", true),
            (_model.Annotations, _model.Theme, _model.Language, _model.BibleVersion, _model.StartDate, _model.IsLoaded));
    }

    [Fact]
    public void Says_what_the_annotations_are_when_there_are_none_and_where_others_are()
    {
        _model.Update(Loaded with
        {
            Annotations = new AnnotationsSummaryState(0, 0, 0, [new("NAA", 1), new("NVI", 3)]),
        });

        Assert.Equal("Highlights, saved verses and notes", _model.Annotations);
        Assert.Equal("1 mark in NAA · 3 marks in NVI", _model.OtherVersions);
    }

    [Theory]
    [InlineData(0.0, "A version (0%)")]
    [InlineData(0.29, "A version (29%)")]
    [InlineData(0.999, "A version (99%)")]
    public void Never_rounds_a_download_up(double progress, string text)
    {
        _model.Update(Loaded with { DownloadProgress = progress });

        Assert.Equal(text, _model.BibleVersion);
    }

    [Fact]
    public void Says_a_plan_starts_today()
    {
        _model.Update(Loaded with { StartDate = Loaded.Today });

        Assert.Equal("Dec 26, 2026 (Today)", _model.StartDate);
    }

    [Theory]
    [InlineData(AccountStatus.LoggedOut, "You're not logged in", "Log in for a better experience.", true, false, false)]
    [InlineData(AccountStatus.Error, "Error", "There was an error while logging in.", false, false, false)]
    [InlineData(AccountStatus.Loading, "", "", false, false, true)]
    public void Offers_to_log_in_only_when_logged_out(
        AccountStatus status, string title, string subtitle, bool canLogin, bool isLoggedIn, bool isLoading)
    {
        _model.Update(Loaded with { Account = new AccountState(status, null, null, null) });

        Assert.Equal((title, subtitle), (_model.AccountTitle, _model.AccountSubtitle));
        Assert.Equal((canLogin, isLoggedIn, isLoading), (_model.CanLogin, _model.IsLoggedIn, _model.IsAccountLoading));
    }

    [Theory]
    [InlineData("Ana", "Ana", "ana@example.com", "Ana")]
    [InlineData(null, "ana@example.com", "", "")]
    public void Shows_who_is_logged_in(string? name, string title, string subtitle, string initialsOf)
    {
        _model.Update(Loaded with { Account = new AccountState(AccountStatus.LoggedIn, name, "ana@example.com", "https://a/b.png") });

        Assert.Equal((title, subtitle, initialsOf), (_model.AccountTitle, _model.AccountSubtitle, _model.Name));
        Assert.Equal((true, false, "https://a/b.png"), (_model.IsLoggedIn, _model.CanLogin, _model.PhotoUrl));
        Assert.Equal("ana@example.com", _model.Email);
    }

    [Fact]
    public void Follows_the_language_the_app_changes_to()
    {
        _model.Update(Loaded);

        _model.UpdateTexts(Recorder.Texts("es"));

        Assert.Equal(("Oscuro", "Portugués (Brasil)"), (_model.Theme, _model.Language));
    }

    [Theory]
    [InlineData(ProfileNotice.NoProgressToDelete, "No progress to delete", NoticeKind.Information)]
    [InlineData(ProfileNotice.LoginRequiresInternet, "You need an internet connection to sign in", NoticeKind.Error)]
    [InlineData(ProfileNotice.LogoutRequiresInternet, "You need an internet connection to sign out safely", NoticeKind.Error)]
    [InlineData(ProfileNotice.DeleteAccountRequiresInternet, "Connect to the internet to delete your account", NoticeKind.Error)]
    [InlineData(ProfileNotice.UpToDate, "You're already on the latest version", NoticeKind.Success)]
    [InlineData(ProfileNotice.UpdateCheckFailed, "Couldn't check for updates. Check your connection and try again.", NoticeKind.Error)]
    public void Says_each_notice(ProfileNotice notice, string text, NoticeKind kind) =>
        Assert.Equal(new AppNotice(kind, text), ProfileModel.NoticeOf(notice, Recorder.Texts().Strings));

    [Theory]
    [InlineData("purchase")]
    [InlineData("day_study")]
    [InlineData("chapter_study")]
    [InlineData("ai_chat")]
    [InlineData("chapter_listening")]
    [InlineData("preferences_theme")]
    [InlineData("preferences_language")]
    [InlineData("preferences_study_suggestion")]
    [InlineData("preferences_bible_version")]
    public void Has_a_text_for_every_reason_to_log_in(string reason) =>
        Assert.NotEmpty(Recorder.Texts().Strings.Get(new LoginWarningState(reason).TextName!));

    [Fact]
    public void Has_no_text_for_a_reason_it_does_not_know() => Assert.Null(new LoginWarningState("new").TextName);
}
