using System.Collections.ObjectModel;
using BiblePlanner.Client.App;
using BiblePlanner.Client.Books;
using BiblePlanner.Client.Connection;
using BiblePlanner.Client.Search;

namespace BiblePlanner.Client.Episodes;

/// <summary>The Episodes screen: draws nothing, only turns the shared state into what the page binds to.</summary>
public sealed class EpisodesModel(Func<object, Task> send) : Observable
{
    // Not a key of the shared code's groups.
    private const string SortedKey = "";

    private readonly EchoedText _echoedSearch = new();
    private readonly SortPick _sortPick = new();
    private EpisodesState? _state;
    private AppTexts? _texts;
    private bool _isLoading = true;
    private bool _isLoaded;
    private bool _isEmpty;
    private bool _hasFailedSeries;
    private bool _hasEpisodes;
    private string _failure = "";
    private ConnectionFailure? _connection;
    private string _search = "";
    private string _correction = "";
    private string _notice = "";
    private NameSortOrder? _sortOrder;
    private IReadOnlyList<EpisodeFilter> _filters = [];
    private IReadOnlyList<SearchSuggestionState> _suggestions = [];
    private bool _canContinue;
    private bool _isContinueLocked;
    private bool _hasProContinuation;
    private string _continueName = "";
    private string _proContinuationName = "";
    private string _continueReason = "";
    private string _about = "";
    private string _proContinuationTitle = "";
    private string _proContinuationEpisode = "";
    private string _continueTitle = "";
    private string _continuePlace = "";
    private string _continueText = "";
    private string? _continueImageUrl;
    private double _continueProgress;

    /// <summary>A state arrived, after the properties took what it says.</summary>
    public event Action? Updated;

    public ObservableCollection<SeriesSectionModel> Sections { get; } = [];

    /// <summary>The episodes a searched passage is in.</summary>
    public ObservableCollection<EpisodeModel> Episodes { get; } = [];

    public bool HasEpisodes { get => _hasEpisodes; private set => Set(ref _hasEpisodes, value); }
    public bool IsLoading { get => _isLoading; private set => Set(ref _isLoading, value); }
    public bool IsLoaded { get => _isLoaded; private set => Set(ref _isLoaded, value); }

    /// <summary>Whether the search or the filters left nothing.</summary>
    public bool IsEmpty { get => _isEmpty; private set => Set(ref _isEmpty, value); }

    /// <summary>Whether some series couldn't load beside the ones on screen.</summary>
    public bool HasFailedSeries { get => _hasFailedSeries; private set => Set(ref _hasFailedSeries, value); }

    /// <summary>Why there is no series at all; empty otherwise.</summary>
    public string Failure { get => _failure; private set => Set(ref _failure, value); }

    /// <summary>What the connection kept from loading; null when it isn't what failed.</summary>
    public ConnectionFailure? Connection { get => _connection; private set => Set(ref _connection, value); }

    public string Search { get => _search; private set => Set(ref _search, value); }

    /// <summary>Says which name's series are shown when nothing matched what was typed; empty otherwise.</summary>
    public string Correction { get => _correction; private set => Set(ref _correction, value); }

    /// <summary>The other names as close as the one shown.</summary>
    public IReadOnlyList<SearchSuggestionState> Suggestions { get => _suggestions; private set => Set(ref _suggestions, value); }

    /// <summary>Says the chapter or verse searched doesn't exist; empty otherwise.</summary>
    public string Notice { get => _notice; private set => Set(ref _notice, value); }

    public NameSortOrder? SortOrder { get => _sortOrder; private set => Set(ref _sortOrder, value); }
    public IReadOnlyList<EpisodeFilter> Filters { get => _filters; private set => Set(ref _filters, value); }

    /// <summary>Whether there is an episode to go on with.</summary>
    public bool CanContinue { get => _canContinue; private set => Set(ref _canContinue, value); }

    public bool IsContinueLocked { get => _isContinueLocked; private set => Set(ref _isContinueLocked, value); }
    /// <summary>What titles the episode, by why it is offered.</summary>
    public string ContinueReason { get => _continueReason; private set => Set(ref _continueReason, value); }

    /// <summary>What the episodes are, until something was heard; empty after that.</summary>
    public string About { get => _about; private set => Set(ref _about, value); }

    /// <summary>Whether the series heard last goes on with a Pro episode, listed under the one to play.</summary>
    public bool HasProContinuation { get => _hasProContinuation; private set => Set(ref _hasProContinuation, value); }
    public string ProContinuationTitle { get => _proContinuationTitle; private set => Set(ref _proContinuationTitle, value); }
    public string ProContinuationEpisode { get => _proContinuationEpisode; private set => Set(ref _proContinuationEpisode, value); }
    public string ProContinuationName { get => _proContinuationName; private set => Set(ref _proContinuationName, value); }
    public string ContinueTitle { get => _continueTitle; private set => Set(ref _continueTitle, value); }
    public string ContinuePlace { get => _continuePlace; private set => Set(ref _continuePlace, value); }
    public string ContinueText { get => _continueText; private set => Set(ref _continueText, value); }

    /// <summary>What it says aloud, with what its lock shows.</summary>
    public string ContinueName { get => _continueName; private set => Set(ref _continueName, value); }
    public string? ContinueImageUrl { get => _continueImageUrl; private set => Set(ref _continueImageUrl, value); }

    /// <summary>From 0 to 100.</summary>
    public double ContinueProgress { get => _continueProgress; private set => Set(ref _continueProgress, value); }

    /// <summary>Forgets a screen of the shared code that is gone, with its search. What it drew stays.</summary>
    public void Reset()
    {
        _state = null;
        _echoedSearch.Reset();
        Search = "";
    }

    public void UpdateTexts(AppTexts texts)
    {
        _texts = texts;
        Draw();
    }

    public void Update(EpisodesState state)
    {
        _state = state;
        if (state.Loaded is { } loaded) _echoedSearch.Sync(loaded.SearchQuery);
        Draw();
    }

    public Task SearchAsync(string query)
    {
        if (!_echoedSearch.Change(query)) return Task.CompletedTask;
        Search = query;
        return send(EpisodesEvents.Search(query));
    }

    /// <summary>The Enter key plays the first episode the search found.</summary>
    public Task SubmitSearchAsync() => send(EpisodesEvents.SubmitSearch);

    public Task SelectSuggestionAsync(SearchSuggestionState suggestion) =>
        send(EpisodesEvents.SelectSuggestion(suggestion.Id));

    public Task OpenFiltersAsync() => send(EpisodesEvents.OpenFilters);

    public Task DismissFiltersAsync() => send(EpisodesEvents.DismissFilters);

    public Task ToggleFilterAsync(EpisodeFilter filter) => send(EpisodesEvents.ToggleFilter(filter));

    public Task OpenSortAsync() => send(EpisodesEvents.OpenSort);

    public Task DismissSortAsync() => send(EpisodesEvents.DismissSort);

    /// <param name="sortOrder">Null for the Bible's own.</param>
    public Task SelectSortOrderAsync(NameSortOrder? sortOrder) => _sortPick.Pick(sortOrder) is { } pick
        ? send(EpisodesEvents.SelectSortOrder(pick))
        : DismissSortAsync();

    public Task ContinueAsync() => send(EpisodesEvents.Continue);

    public Task ContinueWithProAsync() => send(EpisodesEvents.ContinueWithPro);

    public Task RetryAsync() => send(EpisodesEvents.Retry);

    public Task OpenEpisodeAsync(EpisodeModel episode) => send(EpisodesEvents.OpenEpisode(episode.BookId, episode.Number));

    public Task OpenSeriesAsync(SeriesCardModel series) =>
        series.IsComingSoon ? Task.CompletedTask : send(EpisodesEvents.OpenSeries(series.BookId));

    // Either may come first: the episodes' state or the app's language.
    private void Draw()
    {
        if (_state is not { } state || _texts is not { } texts) return;
        if (state.Loaded is { } loaded)
        {
            Search = _echoedSearch.Text;
            SortOrder = loaded.SortOrder;
            _sortPick.Sync(loaded.SortOrder);
            if (!Filters.SequenceEqual(loaded.Filters)) Filters = loaded.Filters;
            HasFailedSeries = loaded.HasFailedSeries;
            DrawSearch(loaded, texts);
            DrawContinue(loaded.ContinueListening, texts);
            DrawSections(loaded, texts);
        }
        IsLoading = state.Content == EpisodesContent.Loading;
        IsLoaded = state.Loaded is not null;
        Failure = SeriesFailure.TextOf(state.Content, state.FailureCause, texts.Strings);
        Connection = SeriesFailure.ConnectionOf(state.FailureCause, texts.Strings);
        if (IsLoaded) Updated?.Invoke();
    }

    private void DrawSearch(LoadedEpisodesState state, AppTexts texts)
    {
        Correction = SearchTexts.CorrectionOf(state.SearchCorrection, texts.Strings);
        var suggestions = state.SearchCorrection?.Suggestions ?? [];
        if (!Suggestions.SequenceEqual(suggestions)) Suggestions = suggestions;
        Notice = SearchTexts.NoticeOf(state.ReferenceNotice, texts.Strings);
        Episodes.Match(
            [.. state.Episodes.Select(found => (found.BookId, found.Episode.Number))],
            episode => (episode.BookId, episode.Number),
            key => new EpisodeModel(key.BookId, key.Number));
        HasEpisodes = state.Episodes.Count > 0;
        for (var i = 0; i < state.Episodes.Count; i++)
        {
            Episodes[i].Update(state.Episodes[i].Episode, state.Episodes[i].BookName, isFound: true, texts.Strings);
        }
    }

    private void DrawContinue(ContinueEpisodeState? episode, AppTexts texts)
    {
        CanContinue = episode is not null;
        if (episode is null) return;
        ContinueTitle = episode.Title;
        // Every introduction has the same title, so the place says which series it opens.
        ContinuePlace = EpisodeTexts.PlaceOf(episode.BookName, episode.EpisodeNumber, texts.Strings);
        ContinueReason = EpisodeTexts.SuggestionOf(episode, texts.Strings);
        About = EpisodeTexts.AboutOf(episode, texts.Strings);
        ContinueText = EpisodeTexts.ActionOf(episode, texts.Strings);
        ContinueName = episode.IsLocked ? $"{ContinueText}, {texts.Strings.Get("episodes_pro")}" : ContinueText;
        ContinueImageUrl = episode.ImageUrl;
        ContinueProgress = episode.Percent;
        IsContinueLocked = episode.IsLocked;
        HasProContinuation = episode.ProContinuation is not null;
        if (episode.ProContinuation is not { } next) return;
        ProContinuationTitle = texts.Strings.Get("episodes_continue_book", next.BookName);
        ProContinuationEpisode = $"{texts.Strings.Get("episodes_continue_book_episode", next.EpisodeNumber, next.Title)} · {texts.Strings.Get("episodes_pro")}";
        ProContinuationName = $"{ProContinuationTitle}, {ProContinuationEpisode}";
    }

    private void DrawSections(LoadedEpisodesState state, AppTexts texts)
    {
        SeriesGroupState[] sections = state.SortedSeries.Count > 0
            ? [new SeriesGroupState(SortedKey, state.SortedSeries)]
            : [.. state.Groups.Where(group => group.Series.Count > 0)];
        Sections.Match(
            [.. sections.Select(section => section.Key)],
            section => section.Key,
            key => new SeriesSectionModel(key));
        for (var i = 0; i < sections.Length; i++)
        {
            var (key, series) = sections[i];
            Sections[i].Update(key == SortedKey ? "" : texts.BookGroupTitle(key), series, state.AreCoverAnimationsEnabled, texts);
        }
        IsEmpty = sections.Length == 0 && state.Episodes.Count == 0 && state.ReferenceNotice is null;
    }
}
