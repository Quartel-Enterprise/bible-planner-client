using BiblePlanner.Client.Listening;

namespace BiblePlanner.Client.Episodes;

/// <summary>Both are null while the player loads. What moves with the episode comes in <see cref="PlayerFrameState"/>.</summary>
/// <param name="IsTheaterOn">Whether the picture has the page's whole width, with nothing beside it.</param>
public sealed record EpisodePlayerState(StoppedEpisodeState? Stopped, LoadedEpisodePlayerState? Loaded, bool IsTheaterOn);

/// <summary>An episode that no longer plays.</summary>
/// <param name="Title">Null until its series loads.</param>
public sealed record StoppedEpisodeState(string BookName, int EpisodeNumber, string? Title);

/// <param name="EpisodeCount">Null, with no Episodes, until the series loads.</param>
/// <param name="HasPicture">False until the episode's files load.</param>
/// <param name="CelebratedCount">How many episodes were heard, to say once that the series is finished.</param>
public sealed record LoadedEpisodePlayerState(
    string BookName,
    int EpisodeNumber,
    int? EpisodeCount,
    string Title,
    int? FirstChapter,
    int? LastChapter,
    EpisodePlayerStatus Status,
    bool IsOffline,
    bool HasPicture,
    double DurationSeconds,
    bool IsAudioOnly,
    bool IsTranscriptOpen,
    IReadOnlyList<TranscriptLineState> Transcript,
    IReadOnlyList<EpisodePartState> Parts,
    IReadOnlyList<EpisodeState> Episodes,
    bool IsFinished,
    EpisodeVote? Vote,
    EpisodeDownload Download,
    int DownloadPercent,
    string ShareLink,
    bool HasPrevious,
    NextEpisodeState? Next,
    int? CountdownSeconds,
    int? CelebratedCount,
    PlayerSettingsState Settings,
    IReadOnlyList<PlayerShortcutState> Shortcuts,
    bool IsShortcutListOpen);

public sealed record TranscriptLineState(int Number, string SpeakerName, double StartSeconds, string Text);

/// <summary>A named part of the episode, which starts where one of its lines does.</summary>
public sealed record EpisodePartState(int LineNumber, string Title, double StartSeconds);

public sealed record NextEpisodeState(int Number, string Title, bool IsLocked);

public enum EpisodeVote
{
    LIKE,
    DISLIKE,
}

/// <summary>The languages by their tag, such as "pt-BR".</summary>
public sealed record PlayerSettingsState(
    bool AreSubtitlesOn,
    bool AreSpeakerNamesOn,
    bool IsAutoPlayOn,
    string Language,
    IReadOnlyList<string> Languages,
    float Speed,
    IReadOnlyList<float> Speeds,
    SleepTimerOption SleepTimer,
    IReadOnlyList<SleepTimerOption> SleepTimerOptions);

/// <param name="Keys">
/// Each by the character it types, a letter with "shift+" before it when Shift is held, or by its name: "space", "left",
/// "right", "up", "down", "home" or "end".
/// </param>
/// <param name="SkippedSeconds">How far it skips, back when negative, or null for one that doesn't.</param>
public sealed record PlayerShortcutState(PlayerShortcut Shortcut, IReadOnlyList<string> Keys, int? SkippedSeconds = null);

public enum PlayerShortcut
{
    PLAY_PAUSE,
    SKIP_BACKWARD_SHORT,
    SKIP_FORWARD_SHORT,
    SKIP_BACKWARD,
    SKIP_FORWARD,
    SEEK_TO_START,
    SEEK_TO_END,
    SEEK_TO_PERCENT,
    SLOWER,
    FASTER,
    PREVIOUS_EPISODE,
    NEXT_EPISODE,
    FULL_SCREEN,
    THEATER_MODE,
    MINIMIZE,
    SUBTITLES,
    TRANSCRIPT,
    MUTE,
    VOLUME_UP,
    VOLUME_DOWN,
    SHORTCUTS_LIST,
}

/// <summary>What the player tells apart from its state: ten times a second a frame, or what went wrong.</summary>
public sealed record EpisodePlayerAction(string Type, PlayerFrameState? Frame = null, EpisodeNotice? Notice = null);

/// <summary>What the page draws at one instant.</summary>
/// <param name="SleepTimerSeconds">Null while nothing counts down.</param>
public sealed record PlayerFrameState(
    double PositionSeconds,
    IReadOnlyList<StageSceneState> Scenes,
    IReadOnlyList<StageElementState> Elements,
    StageSubtitleState? Subtitle,
    string? SpeakerName,
    int? LineNumber,
    int? PartIndex,
    long? SleepTimerSeconds,
    string? ShareLinkAtPosition);

/// <param name="Key">Says it is the same scene when ImageUrl changes, which a renewed grant does.</param>
/// <param name="Progress">From 0 to 1.</param>
public sealed record StageSceneState(string Key, string ImageUrl, SceneMotion Motion, double Progress);

public enum SceneMotion
{
    ZOOM_IN,
    ZOOM_OUT,
    PAN,
}

public sealed record StageSubtitleState(string Text, string? SpeakerName);

public enum StageElementKind
{
    Title,
    Quote,
    Grid,
    List,
    EndCard,
}

/// <summary>Each kind sets the fields it draws. The rows and the items are only the ones already in view.</summary>
public sealed record StageElementState(
    StageElementKind Kind,
    string? Kicker,
    string? Text,
    string? Reference,
    IReadOnlyList<StageRowState> Rows,
    IReadOnlyList<int> HighlightedColumns,
    IReadOnlyList<StageItemState> Items);

public sealed record StageRowState(string? Label, IReadOnlyList<StageItemState> Cells);

/// <summary>A cell of a grid, whose caption goes over it, or an item of a list, whose caption goes under it.</summary>
public sealed record StageItemState(string Text, string? Caption);
