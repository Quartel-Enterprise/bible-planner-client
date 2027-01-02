using BiblePlanner.Client.Books;
using BiblePlanner.Client.Connection;
using BiblePlanner.Client.Search;

namespace BiblePlanner.Client.Episodes;

/// <summary>Refused is App Check not knowing this copy of the app, which trying again won't solve.</summary>
public enum EpisodesContent
{
    Loading,
    Loaded,
    Failed,
    Refused,
    NotPublished,
}

/// <summary>Loaded is only there with the Loaded content.</summary>
/// <param name="FailureCause">Set with a Failed content that the connection explains.</param>
public sealed record EpisodesState(EpisodesContent Content, LoadedEpisodesState? Loaded, ConnectionCause? FailureCause);

/// <param name="Episodes">The ones a searched passage is in.</param>
/// <param name="SortedSeries">With a SortOrder, the series by name, and Groups is empty.</param>
/// <param name="HasFailedSeries">Whether some couldn't load beside the ones that did.</param>
/// <param name="AreCoverAnimationsEnabled">Whether the covers may move, the system's setting aside; false keeps each ImageUrl.</param>
public sealed record LoadedEpisodesState(
    string SearchQuery,
    SearchCorrectionState? SearchCorrection,
    ReferenceNoticeState? ReferenceNotice,
    ContinueEpisodeState? ContinueListening,
    IReadOnlyList<FoundEpisodeState> Episodes,
    IReadOnlyList<SeriesGroupState> Groups,
    IReadOnlyList<SeriesCardState> SortedSeries,
    IReadOnlyList<EpisodeFilter> Filters,
    NameSortOrder? SortOrder,
    bool HasFailedSeries,
    bool AreCoverAnimationsEnabled);

public enum EpisodeFilter
{
    OldTestament,
    NewTestament,
    NotStarted,
    InProgress,
    Completed,
    Downloaded,
}

public enum ContinueEpisodeKind
{
    CONTINUE,
    START,
    LISTEN_AGAIN,
}

public sealed record ContinueEpisodeState(
    string BookName,
    int EpisodeNumber,
    string Title,
    string? ImageUrl,
    int Percent,
    ContinueEpisodeKind Kind,
    bool IsLocked,
    int Minutes,
    EpisodeSuggestionReason Reason,
    bool IsTabIntroduced,
    bool IsFree,
    ProContinuationState? ProContinuation);

/// <summary>Why the shared code offers an episode first, which titles it.</summary>
public enum EpisodeSuggestionReason
{
    CONTINUE,
    START,
    READING_PLAN,
    UP_NEXT,
    LISTEN_AGAIN,
}

/// <summary>The Pro episode the series heard last goes on with, under the one the person can play.</summary>
public sealed record ProContinuationState(string BookName, int EpisodeNumber, string Title);

/// <summary>What a series nobody started costs.</summary>
public enum EpisodeBookAccess
{
    FREE_INTRODUCTION,
    PRO,
    INCLUDED,
}

public sealed record FoundEpisodeState(string BookId, string BookName, EpisodeState Episode);

public sealed record SeriesGroupState(string Key, IReadOnlyList<SeriesCardState> Series);

public sealed record SeriesCardState(
    string BookId,
    string Name,
    string? ImageUrl,
    int FinishedCount,
    int EpisodeCount,
    int Percent,
    bool IsFinished,
    bool IsComingSoon,
    EpisodeBookAccess? UnstartedAccess);

/// <summary>The chapters are null for an episode about none, like a book's introduction. Percents go from 0 to 100.</summary>
public sealed record EpisodeState(
    int Number,
    string Title,
    string? ImageUrl,
    int? FirstChapter,
    int? LastChapter,
    int Minutes,
    int Percent,
    bool IsFinished,
    bool IsLocked,
    EpisodePlayback Playback,
    EpisodeDownload Download,
    int DownloadPercent);

public enum EpisodePlayback
{
    NONE,
    LOADING,
    PLAYING,
    PAUSED,
}

/// <summary>Unavailable where the app keeps no downloads.</summary>
public enum EpisodeDownload
{
    Unavailable,
    None,
    Downloading,
    Downloaded,
}

/// <summary>Loaded is only there with the Loaded content.</summary>
public sealed record SeriesState(EpisodesContent Content, LoadedSeriesState? Loaded, ConnectionCause? FailureCause);

/// <param name="CelebratedCount">How many episodes were heard, to say once that the series is finished.</param>
/// <param name="AreCoverAnimationsEnabled">Whether the covers may move, the system's setting aside; false keeps ImageUrl.</param>
public sealed record LoadedSeriesState(
    string BookId,
    string Name,
    string? ImageUrl,
    bool AreCoverAnimationsEnabled,
    int FinishedCount,
    int EpisodeCount,
    int Percent,
    bool IsFinished,
    int? CelebratedCount,
    ContinueActionState? ContinueAction,
    IReadOnlyList<SeriesPartState> Parts,
    EpisodeDownloadsState? Downloads);

/// <summary>The episodes on this PC, of every series.</summary>
public sealed record EpisodeDownloadsState(IReadOnlyList<DownloadedEpisodeState> Episodes, long TotalBytes);

/// <param name="Language">By its tag: an episode can be here in more than one.</param>
public sealed record DownloadedEpisodeState(string BookId, string BookName, int EpisodeNumber, string Language, long Bytes);

public sealed record ContinueActionState(int EpisodeNumber, ContinueEpisodeKind Kind);

/// <param name="Title">Only when the series names its parts.</param>
public sealed record SeriesPartState(bool IsIntroduction, string? Title, IReadOnlyList<EpisodeState> Episodes);

/// <summary>The series of a book's page: one that is visible, but neither coming soon nor loaded, is still loading.</summary>
public sealed record BookSeriesState(bool IsVisible, bool IsComingSoon, LoadedBookSeriesState? Loaded);

/// <param name="IsStarting">While the episode asked for is on its way.</param>
/// <param name="AreCoverAnimationsEnabled">Whether the covers may move, the system's setting aside; false keeps ImageUrl.</param>
public sealed record LoadedBookSeriesState(
    string BookId,
    string? ImageUrl,
    bool AreCoverAnimationsEnabled,
    int FinishedCount,
    int EpisodeCount,
    int Percent,
    bool IsFinished,
    ContinueActionState? ContinueAction,
    bool IsStarting);

/// <summary>Playing is null while no episode does.</summary>
public sealed record EpisodeBarState(EpisodePlayingState? Playing);

/// <param name="Percent">From 0 to 100; null while the episode can't load.</param>
public sealed record EpisodePlayingState(
    string Title,
    string SeriesTitle,
    int EpisodeNumber,
    EpisodePlayerStatus Status,
    float? Percent);

public enum EpisodePlayerStatus
{
    LOADING,
    PLAYING,
    PAUSED,
    ENDED,
    FAILED,
}
