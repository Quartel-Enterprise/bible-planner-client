using BiblePlanner.Client.Localization;

namespace BiblePlanner.Client.Versions;

public sealed class VersionModel(string id) : Observable
{
    private string _name = "";
    private string _status = "";
    private string _waiting = "";
    private string _selectName = "";
    private string _deleteText = "";
    private string _downloadText = "";
    private string _pauseText = "";
    private string _resumeText = "";
    private string _updateText = "";
    private double _progress;
    private bool _isSelected;
    private bool _isInProgress;
    private bool _isPaused;
    private bool _canDownload;
    private bool _canPause;
    private bool _canUpdate;
    private bool _canDelete;

    public string Id { get; } = id;

    /// <summary>The first letters of its id, as the other apps show them.</summary>
    public string Abbreviation { get; } = id[..Math.Min(3, id.Length)].ToUpperInvariant();

    public string Name { get => _name; private set => Set(ref _name, value); }
    public string Status { get => _status; private set => Set(ref _status, value); }

    /// <summary>Says another device picked it, empty otherwise.</summary>
    public string Waiting { get => _waiting; private set => Set(ref _waiting, value); }

    /// <summary>What a screen reader says for the choice of this version.</summary>
    public string SelectName { get => _selectName; private set => Set(ref _selectName, value); }

    // What each of its buttons says.
    public string DeleteText { get => _deleteText; private set => Set(ref _deleteText, value); }
    public string DownloadText { get => _downloadText; private set => Set(ref _downloadText, value); }
    public string PauseText { get => _pauseText; private set => Set(ref _pauseText, value); }
    public string ResumeText { get => _resumeText; private set => Set(ref _resumeText, value); }
    public string UpdateText { get => _updateText; private set => Set(ref _updateText, value); }

    /// <summary>From 0 to 100.</summary>
    public double Progress { get => _progress; private set => Set(ref _progress, value); }

    public bool IsSelected { get => _isSelected; private set => Set(ref _isSelected, value); }
    public bool IsInProgress { get => _isInProgress; private set => Set(ref _isInProgress, value); }
    public bool IsPaused { get => _isPaused; private set => Set(ref _isPaused, value); }
    public bool CanDownload { get => _canDownload; private set => Set(ref _canDownload, value); }
    public bool CanPause { get => _canPause; private set => Set(ref _canPause, value); }
    public bool CanUpdate { get => _canUpdate; private set => Set(ref _canUpdate, value); }

    /// <summary>Also stops a download in progress.</summary>
    public bool CanDelete { get => _canDelete; private set => Set(ref _canDelete, value); }

    internal void Update(VersionState version, AppStrings strings)
    {
        var download = version.Download.Status;
        Name = version.Name;
        Status = DownloadTexts.Status(version, strings);
        Waiting = version.IsWaitingForDownload ? strings.Get("bible_version_waiting_for_download") : "";
        SelectName = string.Join(", ", new[] { Name, Status, Waiting }.Where(text => text != ""));
        DeleteText = strings.Get("bible_version_delete");
        DownloadText = strings.Get("bible_version_download");
        PauseText = strings.Get("bible_version_pause");
        ResumeText = strings.Get("bible_version_resume");
        UpdateText = strings.Get("bible_version_update");
        Progress = version.Download.Progress * 100;
        IsSelected = version.IsSelected;
        IsInProgress = download is DownloadStatus.Downloading or DownloadStatus.Paused;
        IsPaused = download == DownloadStatus.Paused;
        CanDownload = download == DownloadStatus.NotStarted;
        CanPause = download == DownloadStatus.Downloading;
        CanUpdate = download == DownloadStatus.Downloaded && version.HasPendingUpdate;
        CanDelete = IsInProgress || (download == DownloadStatus.Downloaded && !version.HasPendingUpdate);
    }
}
