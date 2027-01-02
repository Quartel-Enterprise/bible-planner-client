using System.Collections.ObjectModel;
using BiblePlanner.Client.App;
using BiblePlanner.Client.Connection;
using BiblePlanner.Client.Localization;
using BiblePlanner.Client.Versions;

namespace BiblePlanner.Client.Episodes;

/// <summary>A part of a series, such as its introduction, with its episodes.</summary>
public sealed class SeriesPartModel(int index) : Observable
{
    private string _title = "";

    public int Index { get; } = index;
    public ObservableCollection<EpisodeModel> Episodes { get; } = [];
    public string Title { get => _title; private set => Set(ref _title, value); }

    internal void Update(string bookId, string seriesName, SeriesPartState state, AppStrings strings)
    {
        Title = state switch
        {
            { IsIntroduction: true } => strings.Get("episodes_part_introduction"),
            { Title: { } title } => title,
            { Episodes: [var first, .., var last] } => strings.Get("episodes_part_range", first.Number, last.Number),
            { Episodes: [var only] } => strings.Get("episodes_episode_number", only.Number),
            _ => "",
        };
        Episodes.Match([.. state.Episodes.Select(episode => episode.Number)], episode => episode.Number, number => new EpisodeModel(bookId, number));
        for (var i = 0; i < state.Episodes.Count; i++) Episodes[i].Update(state.Episodes[i], seriesName, isFound: false, strings);
    }
}

/// <summary>A series: draws nothing, only turns the shared state into what the page binds to.</summary>
public sealed class SeriesPageModel(Func<object, Task> send) : Observable
{
    private readonly LeaveOnce _leave = new(send, SeriesEvents.Back, TimeProvider.System);
    private SeriesState? _state;
    private AppTexts? _texts;
    private bool _isLoading = true;
    private bool _isLoaded;
    private bool _canRetry;
    private string _failure = "";
    private ConnectionFailure? _connection;
    private string _title = "";
    private string _progressText = "";
    private string _continueText = "";
    private string? _imageUrl;
    private string _coverBook = "";
    private double _progress;
    private int? _celebratedCount;
    private bool _keepsDownloads;
    private string _downloadsTotal = "";
    private IReadOnlyList<DownloadedEpisodeRow> _downloads = [];

    public ObservableCollection<SeriesPartModel> Parts { get; } = [];
    public bool IsLoading { get => _isLoading; private set => Set(ref _isLoading, value); }
    public bool IsLoaded { get => _isLoaded; private set => Set(ref _isLoaded, value); }

    /// <summary>Why the series isn't on screen; empty otherwise.</summary>
    public string Failure { get => _failure; private set => Set(ref _failure, value); }

    /// <summary>What the connection kept from loading; null when it isn't what failed.</summary>
    public ConnectionFailure? Connection { get => _connection; private set => Set(ref _connection, value); }

    /// <summary>Not for a series that isn't out yet, which another try won't bring.</summary>
    public bool CanRetry { get => _canRetry; private set => Set(ref _canRetry, value); }

    public string Title { get => _title; private set => Set(ref _title, value); }
    public string ProgressText { get => _progressText; private set => Set(ref _progressText, value); }

    /// <summary>What the button that plays says; empty with nothing to play.</summary>
    public string ContinueText { get => _continueText; private set => Set(ref _continueText, value); }

    public string? ImageUrl { get => _imageUrl; private set => Set(ref _imageUrl, value); }

    /// <summary>The book whose animated cover goes over the picture, or empty where only the picture shows.</summary>
    public string CoverBook { get => _coverBook; private set => Set(ref _coverBook, value); }

    /// <summary>From 0 to 100.</summary>
    public double Progress { get => _progress; private set => Set(ref _progress, value); }

    /// <summary>Whether episodes can be downloaded at all.</summary>
    public bool KeepsDownloads { get => _keepsDownloads; private set => Set(ref _keepsDownloads, value); }

    /// <summary>The episodes on this PC, of every series.</summary>
    public IReadOnlyList<DownloadedEpisodeRow> Downloads { get => _downloads; private set => Set(ref _downloads, value); }

    /// <summary>What they take together.</summary>
    public string DownloadsTotal { get => _downloadsTotal; private set => Set(ref _downloadsTotal, value); }

    /// <summary>The episodes heard of a series just finished, until the person was told; null otherwise.</summary>
    public int? CelebratedCount { get => _celebratedCount; private set => Set(ref _celebratedCount, value); }

    public void UpdateTexts(AppTexts texts)
    {
        _texts = texts;
        Draw();
    }

    public void Update(SeriesState state)
    {
        _state = state;
        Draw();
    }

    public Task ContinueAsync() => send(SeriesEvents.Continue);

    public Task RetryAsync() => send(SeriesEvents.Retry);

    public Task OpenEpisodeAsync(EpisodeModel episode) => send(SeriesEvents.OpenEpisode(episode.Number));

    public Task ToggleFinishedAsync(EpisodeModel episode) =>
        send(SeriesEvents.SetFinished(episode.Number, !episode.IsFinished));

    /// <summary>Downloads the episode or stops doing it.</summary>
    /// <returns>Whether it is on this PC already, which asks the person before it goes.</returns>
    public async Task<bool> ToggleDownloadAsync(EpisodeModel episode)
    {
        if (episode.IsDownloaded) return true;
        await send(episode.IsDownloading
            ? SeriesEvents.CancelDownload(episode.Number)
            : SeriesEvents.Download(episode.Number));
        return false;
    }

    public Task DeleteDownloadAsync(EpisodeModel episode) => send(SeriesEvents.DeleteDownload(episode.Number));

    public Task DeleteListedDownloadAsync(DownloadedEpisodeRow row) => send(
        SeriesEvents.DeleteListedDownload(row.Episode.BookId, row.Episode.EpisodeNumber, row.Episode.Language));

    public Task ReportDownloadsOpenedAsync() => send(SeriesEvents.OpenDownloads);

    public Task DeleteAllDownloadsAsync() => send(SeriesEvents.DeleteAllDownloads);

    public Task FinishCelebrationAsync(int episodeCount) => send(SeriesEvents.Celebrated(episodeCount));

    public Task GoBackAsync() => _leave.LeaveAsync();

    private void DrawDownloads(EpisodeDownloadsState? downloads, AppTexts texts)
    {
        KeepsDownloads = downloads is not null;
        DownloadsTotal = downloads is null
            ? ""
            : texts.Strings.Get("episodes_downloads_total", DownloadTexts.Size(downloads.TotalBytes, texts.Strings));
        IReadOnlyList<DownloadedEpisodeRow> rows = downloads is null ? [] : DownloadedEpisodeRow.From(downloads, texts);
        // Last, since it is what an open list is drawn again for.
        if (!Downloads.SequenceEqual(rows)) Downloads = rows;
    }

    /// <summary>The book it is about, null while it loads.</summary>
    public string? BookId => _state?.Loaded?.BookId;

    private void Draw()
    {
        if (_state is not { } state || _texts is not { } texts) return;
        var strings = texts.Strings;
        if (state.Loaded is { } series)
        {
            Title = series.Name;
            ImageUrl = series.ImageUrl;
            CoverBook = SeriesCover.BookOf(series.BookId, series.ImageUrl, series.AreCoverAnimationsEnabled);
            Progress = series.Percent;
            ProgressText = EpisodeTexts.ProgressOf(
                series.FinishedCount,
                series.EpisodeCount,
                series.Percent,
                series.IsFinished,
                strings);
            ContinueText = series.ContinueAction is { } action
                ? EpisodeTexts.ContinueOf(action.Kind, action.EpisodeNumber, strings)
                : "";
            Parts.Match([.. Enumerable.Range(0, series.Parts.Count)], part => part.Index, index => new SeriesPartModel(index));
            for (var i = 0; i < series.Parts.Count; i++) Parts[i].Update(series.BookId, series.Name, series.Parts[i], strings);
        }
        DrawDownloads(state.Loaded?.Downloads, texts);
        IsLoading = state.Content == EpisodesContent.Loading;
        IsLoaded = state.Loaded is not null;
        Failure = SeriesFailure.TextOf(state.Content, state.FailureCause, strings);
        Connection = SeriesFailure.ConnectionOf(state.FailureCause, strings);
        CanRetry = state.Content is EpisodesContent.Failed or EpisodesContent.Refused;
        CelebratedCount = state.Loaded?.CelebratedCount;
    }
}
