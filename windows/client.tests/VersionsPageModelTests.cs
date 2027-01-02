using BiblePlanner.Client.Connection;
using BiblePlanner.Client.Versions;
using Xunit;

namespace BiblePlanner.Client.Tests;

public sealed class VersionsPageModelTests
{
    private static readonly VersionState Nvi = new(
        "NVI",
        "A version",
        IsSelected: true,
        IsWaitingForDownload: false,
        HasPendingUpdate: false,
        new DownloadState(DownloadStatus.Downloaded, 0, ""),
        SizeInBytes: 4_300_000);

    private static readonly VersionsState Loaded = new(
        VersionsStatus.Loaded,
        null,
        [new("pt-BR", [Nvi])],
        SearchQuery: "",
        SearchCorrection: null,
        [new(null, false), new("pt-BR", true)],
        IsSyncOn: true);

    private readonly Recorder _shared = new();
    private readonly VersionsPageModel _model;

    public VersionsPageModelTests()
    {
        _model = new VersionsPageModel(_shared.SendAsync);
        _model.UpdateTexts(Recorder.Texts());
    }

    [Fact]
    public void Shows_the_versions_under_their_language()
    {
        _model.Update(Loaded);

        var group = Assert.Single(_model.Groups);
        Assert.Equal("Portuguese (Brazil)", group.Title);
        var version = Assert.Single(group.Versions);
        Assert.Equal(("NVI", "A version", true), (version.Abbreviation, version.Name, version.IsSelected));
        Assert.Equal((true, false, false), (_model.IsLoaded, _model.IsLoading, _model.IsFailed));
    }

    [Theory]
    [InlineData(DownloadStatus.NotStarted, false, "4.3 MB", "download")]
    [InlineData(DownloadStatus.Downloading, false, "Downloading 50% · 2.1 MB of 4.3 MB", "delete pause")]
    [InlineData(DownloadStatus.Paused, false, "Paused 50% · 2.1 MB of 4.3 MB", "delete resume")]
    [InlineData(DownloadStatus.Downloaded, false, "Downloaded · 4.3 MB", "delete")]
    [InlineData(DownloadStatus.Downloaded, true, "Update available · 4.3 MB", "update")]
    public void Offers_what_the_download_allows(DownloadStatus status, bool hasUpdate, string text, string actions)
    {
        _model.Update(With(Nvi with { HasPendingUpdate = hasUpdate, Download = new(status, 0.5, "50") }));

        var version = _model.Groups[0].Versions[0];
        (bool Can, string Name)[] offered =
        [
            (version.CanDownload, "download"),
            (version.CanDelete, "delete"),
            (version.CanPause, "pause"),
            (version.IsPaused, "resume"),
            (version.CanUpdate, "update"),
        ];
        Assert.Equal(text, version.Status);
        Assert.Equal(actions, string.Join(' ', offered.Where(action => action.Can).Select(action => action.Name)));
    }

    [Fact]
    public void Names_the_buttons_in_the_language_the_app_changes_to()
    {
        _model.Update(Loaded);
        var version = _model.Groups[0].Versions[0];
        Assert.Equal(("Delete", "Pause"), (version.DeleteText, version.PauseText));

        _model.UpdateTexts(Recorder.Texts("pt-BR"));

        Assert.Equal(("Excluir", "Pausar"), (version.DeleteText, version.PauseText));
    }

    [Fact]
    public void Says_what_to_do_with_a_version_of_unknown_size()
    {
        _model.Update(With(Nvi with { SizeInBytes = null, Download = new(DownloadStatus.NotStarted, 0, "") }));

        Assert.Equal("Click to download", _model.Groups[0].Versions[0].Status);
    }

    [Fact]
    public void Tells_the_version_another_device_picked()
    {
        _model.Update(With(Nvi with { IsWaitingForDownload = true }));

        var version = _model.Groups[0].Versions[0];
        Assert.Equal("Chosen on another device. Used here once downloaded.", version.Waiting);
        Assert.EndsWith(version.Waiting, version.SelectName, StringComparison.Ordinal);
    }

    [Fact]
    public async Task Names_the_filters_and_sends_the_one_picked()
    {
        _model.Update(Loaded);

        Assert.Equal(["Downloaded", "Portuguese (Brazil)"], _model.Filters.Select(filter => filter.Text));
        Assert.True(_model.IsFiltering);
        await _model.ToggleFilterAsync(_model.Filters[0]);
        await _model.ToggleFilterAsync(_model.Filters[1]);

        Assert.Equal(
            ["""{"type":"toggleFilter","language":null}""", """{"type":"toggleFilter","language":"pt-BR"}"""],
            _shared.Sent);
    }

    [Fact]
    public void Says_why_no_version_is_shown()
    {
        _model.Update(Loaded with { Groups = [], SearchQuery = " xyz " });
        Assert.Equal("Nothing matches “xyz”.", _model.NoResults);

        _model.Update(Loaded with { Groups = [] });
        Assert.Equal("No version matches the filters you picked.", _model.NoResults);

        _model.Update(new VersionsState(VersionsStatus.Failed, null, [], "", null, [], false));
        Assert.Equal(("", true), (_model.NoResults, _model.IsFailed));
    }

    [Fact]
    public void Says_why_the_connection_kept_the_versions_away()
    {
        _model.Update(new VersionsState(VersionsStatus.Failed, ConnectionCause.CaptivePortal, [], "", null, [], false));

        Assert.Equal((false, false, false), (_model.IsFailed, _model.IsLoaded, _model.IsLoading));
        Assert.Equal("This network asks you to sign in", _model.Connection!.Title);
        Assert.StartsWith("The Bible versions didn't load.", _model.Connection.Message, StringComparison.Ordinal);

        _model.Update(Loaded);

        Assert.Null(_model.Connection);
    }

    [Theory]
    [InlineData(VersionsStatus.Failed, null, true)]
    [InlineData(VersionsStatus.Loading, ConnectionCause.Offline, false)]
    [InlineData(VersionsStatus.Loaded, ConnectionCause.Offline, false)]
    public void Explains_the_connection_only_for_versions_that_failed_because_of_it(
        VersionsStatus status, ConnectionCause? cause, bool isFailed)
    {
        _model.Update(Loaded with { Status = status, FailureCause = cause });

        Assert.Equal((null, isFailed), (_model.Connection, _model.IsFailed));
    }

    [Fact]
    public async Task Keeps_what_was_typed_while_the_versions_load_again()
    {
        _model.Update(Loaded);
        await _model.SearchAsync("n");

        _model.Update(new VersionsState(VersionsStatus.Loading, null, [], "", null, [], false));

        Assert.Equal("n", _model.Search);
    }

    private static VersionsState With(VersionState version) => Loaded with { Groups = [new("pt-BR", [version])] };
}
