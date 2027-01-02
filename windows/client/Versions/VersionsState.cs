using BiblePlanner.Client.Connection;
using BiblePlanner.Client.Search;

namespace BiblePlanner.Client.Versions;

/// <param name="IsSyncOn">Whether the version goes with the account to the other devices, which takes one.</param>
/// <param name="Groups">By language, in the order to show; empty when nothing matches the search or the filters.</param>
public sealed record VersionsState(
    VersionsStatus Status,
    ConnectionCause? FailureCause,
    IReadOnlyList<VersionGroupState> Groups,
    string SearchQuery,
    SearchCorrectionState? SearchCorrection,
    IReadOnlyList<VersionFilterState> Filters,
    bool IsSyncOn);

public enum VersionsStatus
{
    Loading,
    Loaded,
    Failed,
}

/// <param name="Language">Its locale tag, like "pt-BR".</param>
public sealed record VersionGroupState(string Language, IReadOnlyList<VersionState> Versions);

/// <param name="IsWaitingForDownload">Picked on another device, and selected here once it is downloaded.</param>
public sealed record VersionState(
    string Id,
    string Name,
    bool IsSelected,
    bool IsWaitingForDownload,
    bool HasPendingUpdate,
    DownloadState Download,
    long? SizeInBytes);

/// <param name="Language">Null for the filter of the downloaded versions.</param>
public sealed record VersionFilterState(string? Language, bool IsSelected);

/// <param name="Progress">From 0 to 1.</param>
/// <param name="ProgressText">The percentage, without its sign.</param>
public sealed record DownloadState(DownloadStatus Status, double Progress, string ProgressText);

public enum DownloadStatus
{
    NotStarted,
    Downloading,
    Paused,
    Downloaded,
}

public sealed record DeleteVersionState(bool IsDeleting);

public sealed record PendingUpdatesState(IReadOnlyList<PendingUpdateState> Versions);

public sealed record PendingUpdateState(string Id, string Name, long? SizeInBytes, bool IsSelected);
