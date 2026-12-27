using BiblePlanner.Client.Localization;

namespace BiblePlanner.Client.Episodes;

/// <summary>An episode's row, in its series or among what a search found.</summary>
public sealed class EpisodeModel(string bookId, int number) : Observable
{
    private bool _isDownloaded;
    private string _place = "";
    private string _title = "";
    private string _details = "";
    private string _openName = "";
    private string? _imageUrl;
    private double _progress;
    private bool _isLocked;
    private bool _isLoading;
    private bool _isPlaying;
    private bool _isActive;
    private bool _isFinished;
    private bool _canDownload;
    private bool _isDownloading;
    private double _downloadProgress;
    private string _downloadName = "";
    private string _finishedName = "";

    public string BookId { get; } = bookId;
    public int Number { get; } = number;

    /// <summary>Its number, after the series' name among what a search found.</summary>
    public string Place { get => _place; private set => Set(ref _place, value); }

    public string Title { get => _title; private set => Set(ref _title, value); }
    public string Details { get => _details; private set => Set(ref _details, value); }

    /// <summary>All of the row, to say aloud.</summary>
    public string OpenName { get => _openName; private set => Set(ref _openName, value); }

    public string? ImageUrl { get => _imageUrl; private set => Set(ref _imageUrl, value); }

    /// <summary>From 0 to 100.</summary>
    public double Progress { get => _progress; private set => Set(ref _progress, value); }

    public bool IsLocked { get => _isLocked; private set => Set(ref _isLocked, value); }
    public bool IsLoading { get => _isLoading; private set => Set(ref _isLoading, value); }
    public bool IsPlaying { get => _isPlaying; private set => Set(ref _isPlaying, value); }

    /// <summary>Whether it is the episode in the player, playing or not.</summary>
    public bool IsActive { get => _isActive; private set => Set(ref _isActive, value); }

    public bool IsFinished { get => _isFinished; private set => Set(ref _isFinished, value); }
    public bool CanDownload { get => _canDownload; private set => Set(ref _canDownload, value); }
    public bool IsDownloading { get => _isDownloading; private set => Set(ref _isDownloading, value); }

    /// <summary>Whether it is on this PC, to play without a connection.</summary>
    public bool IsDownloaded { get => _isDownloaded; private set => Set(ref _isDownloaded, value); }

    /// <summary>From 0 to 100.</summary>
    public double DownloadProgress { get => _downloadProgress; private set => Set(ref _downloadProgress, value); }

    /// <summary>What the download button does now.</summary>
    public string DownloadName { get => _downloadName; private set => Set(ref _downloadName, value); }

    /// <summary>What the button that marks it does now.</summary>
    public string FinishedName { get => _finishedName; private set => Set(ref _finishedName, value); }

    /// <param name="isFound">Among what a search found, where the place names the series too.</param>
    internal void Update(EpisodeState state, string seriesName, bool isFound, AppStrings strings)
    {
        Place = isFound
            ? EpisodeTexts.PlaceOf(seriesName, state.Number, strings)
            : strings.Get("episodes_episode_number", state.Number);
        Title = state.Title;
        Details = EpisodeTexts.DetailsOf(state, strings);
        OpenName = $"{Place}, {Title}, {Details}";
        ImageUrl = state.ImageUrl;
        Progress = state.Percent;
        IsLocked = state.IsLocked;
        IsLoading = state.Playback == EpisodePlayback.LOADING;
        IsPlaying = state.Playback == EpisodePlayback.PLAYING;
        IsActive = state.Playback != EpisodePlayback.NONE;
        IsFinished = state.IsFinished;
        CanDownload = state.Download != EpisodeDownload.Unavailable;
        IsDownloading = state.Download == EpisodeDownload.Downloading;
        IsDownloaded = state.Download == EpisodeDownload.Downloaded;
        DownloadProgress = state.DownloadPercent;
        DownloadName = state.Download switch
        {
            EpisodeDownload.Downloading => strings.Get("episodes_download_cancel", state.DownloadPercent),
            EpisodeDownload.Downloaded => strings.Get("episodes_downloads_remove_item", seriesName, state.Number),
            _ => strings.Get("episodes_download"),
        };
        FinishedName = strings.Get(state.IsFinished ? "episodes_mark_not_listened" : "episodes_mark_listened");
    }
}
