using System.Collections.ObjectModel;
using BiblePlanner.Client.App;
using BiblePlanner.Client.Connection;
using BiblePlanner.Client.Search;

namespace BiblePlanner.Client.Versions;

/// <param name="Language">Null for the downloaded versions.</param>
public sealed record VersionFilterItem(string? Language, string Text, bool IsSelected);

/// <summary>The Bible versions: draws nothing, only turns the shared state into what the page binds to.</summary>
public sealed class VersionsPageModel(Func<object, Task> send) : Observable
{
    private readonly EchoedText _echoedSearch = new();
    private readonly LeaveOnce _leave = new(send, VersionsEvents.Back, TimeProvider.System);
    private VersionsState? _state;
    private AppTexts? _texts;
    private bool _isLoading = true;
    private bool _isLoaded;
    private bool _isFailed;
    private ConnectionFailure? _connection;
    private string _search = "";
    private string _correction = "";
    private string _noResults = "";
    private bool _isFiltering;
    private bool _isSyncOn;
    private IReadOnlyList<SearchSuggestionState> _suggestions = [];
    private IReadOnlyList<VersionFilterItem> _filters = [];

    public ObservableCollection<VersionGroupModel> Groups { get; } = [];
    public bool IsLoading { get => _isLoading; private set => Set(ref _isLoading, value); }
    public bool IsLoaded { get => _isLoaded; private set => Set(ref _isLoaded, value); }
    public bool IsFailed { get => _isFailed; private set => Set(ref _isFailed, value); }

    /// <summary>What the connection kept from loading; null when it isn't what failed.</summary>
    public ConnectionFailure? Connection { get => _connection; private set => Set(ref _connection, value); }
    public string Search { get => _search; private set => Set(ref _search, value); }
    public string Correction { get => _correction; private set => Set(ref _correction, value); }
    public IReadOnlyList<SearchSuggestionState> Suggestions { get => _suggestions; private set => Set(ref _suggestions, value); }

    /// <summary>Why no version is shown, empty when some are.</summary>
    public string NoResults { get => _noResults; private set => Set(ref _noResults, value); }

    public IReadOnlyList<VersionFilterItem> Filters { get => _filters; private set => Set(ref _filters, value); }
    public bool IsFiltering { get => _isFiltering; private set => Set(ref _isFiltering, value); }
    public bool IsSyncOn { get => _isSyncOn; private set => Set(ref _isSyncOn, value); }

    public void UpdateTexts(AppTexts texts)
    {
        _texts = texts;
        Draw();
    }

    public void Update(VersionsState state)
    {
        _state = state;
        if (state.Status == VersionsStatus.Loaded) _echoedSearch.Sync(state.SearchQuery);
        Draw();
    }

    public Task SelectAsync(VersionModel version) => send(VersionsEvents.Select(version.Id));

    public Task DownloadAsync(VersionModel version) => send(VersionsEvents.Download(version.Id));

    public Task PauseAsync(VersionModel version) => send(VersionsEvents.Pause(version.Id));

    public Task ResumeAsync(VersionModel version) => send(VersionsEvents.Resume(version.Id));

    public Task UpdateVersionAsync(VersionModel version) => send(VersionsEvents.Update(version.Id));

    public Task DeleteAsync(VersionModel version) => send(VersionsEvents.Delete(version.Id));

    public Task SearchAsync(string query)
    {
        if (!_echoedSearch.Change(query)) return Task.CompletedTask;
        Search = query;
        return send(VersionsEvents.Search(query));
    }

    public Task SelectSuggestionAsync(SearchSuggestionState suggestion) =>
        send(VersionsEvents.SelectSuggestion(suggestion.Id));

    public Task OpenFiltersAsync() => send(VersionsEvents.OpenFilters);

    public Task DismissFiltersAsync() => send(VersionsEvents.DismissFilters);

    public Task ToggleFilterAsync(VersionFilterItem filter) => send(VersionsEvents.ToggleFilter(filter.Language));

    public Task ClearFiltersAsync() => send(VersionsEvents.ClearFilters);

    public Task RetryAsync() => send(VersionsEvents.Retry);

    public Task GoBackAsync() => _leave.LeaveAsync();

    private void Draw()
    {
        if (_state is not { } state || _texts is not { } texts) return;
        var strings = texts.Strings;
        Search = _echoedSearch.Text;
        Correction = state.SearchCorrection is { } correction
            ? strings.Get("search_showing", correction.ShownName, correction.TypedQuery)
            : "";
        var suggestions = state.SearchCorrection?.Suggestions ?? [];
        if (!Suggestions.SequenceEqual(suggestions)) Suggestions = suggestions;
        VersionFilterItem[] filters = [.. state.Filters.Select(filter => new VersionFilterItem(
            filter.Language,
            filter.Language is null
                ? strings.Get("bible_version_filter_downloaded")
                : texts.LanguageName(filter.Language),
            filter.IsSelected))];
        if (!Filters.SequenceEqual(filters)) Filters = filters;
        IsFiltering = filters.Any(filter => filter.IsSelected);
        Groups.Match(
            [.. state.Groups.Select(group => group.Language)],
            group => group.Language,
            language => new VersionGroupModel(language));
        for (var i = 0; i < state.Groups.Count; i++) Groups[i].Update(state.Groups[i], texts);
        IsSyncOn = state.IsSyncOn;
        IsLoading = state.Status == VersionsStatus.Loading;
        IsLoaded = state.Status == VersionsStatus.Loaded;
        Connection = state is { Status: VersionsStatus.Failed, FailureCause: { } cause }
            ? ConnectionFailure.Of(cause, strings.Get("bible_version_connection_subject"), strings)
            : null;
        IsFailed = state.Status == VersionsStatus.Failed && Connection is null;
        NoResults = !IsLoaded || Groups.Count > 0 ? ""
            : string.IsNullOrWhiteSpace(state.SearchQuery) ? strings.Get("bible_version_no_results_filters")
            : strings.Get("bible_version_no_results_query", state.SearchQuery.Trim());
    }
}
