namespace BiblePlanner.Client.Audio;

/// <summary>What the player is asked to do. Times are in milliseconds.</summary>
/// <param name="Take">Counts every start, seek, pause and speed; what is reported repeats it.</param>
/// <param name="File">What play plays, when it is on this PC.</param>
/// <param name="Url">What play plays, when it streams.</param>
/// <param name="ArtworkKey">Names the picture of show, whose address changes with each renewed permission.</param>
/// <param name="CanSkip">Whether show is of an episode, whose buttons go back and forth in time.</param>
public sealed record AudioCommand(
    string Type,
    int PlaybackId = 0,
    int Take = 0,
    string? File = null,
    string? Url = null,
    long Position = 0,
    double Speed = 1,
    string Title = "",
    string Subtitle = "",
    string? ArtworkUrl = null,
    string? ArtworkKey = null,
    bool CanSkip = false,
    long Elapsed = 0,
    long Total = 0,
    bool IsLoaded = false,
    bool IsPlaying = false)
{
    public const string Play = "play";
    public const string Seek = "seek";
    public const string SetSpeed = "setSpeed";
    public const string Pause = "pause";
    public const string Release = "release";
    public const string Show = "show";
    public const string Hide = "hide";
}

/// <summary>The keyboard's, and the ones of Windows' media controls.</summary>
public enum MediaButton
{
    Play,
    Pause,
    Stop,
    Next,
    Previous,
    FastForward,
    Rewind,
}

public static class AudioEvents
{
    /// <param name="isAdvancing">False while it is paused or still loads.</param>
    public static object Position(int take, TimeSpan position, bool isAdvancing) =>
        new { type = "position", take, position = (long)position.TotalMilliseconds, isAdvancing };

    public static object Ended(int playbackId) => new { type = "ended", playbackId };

    /// <param name="isFileUnreadable">Whether the file itself is broken, which has it downloaded again.</param>
    public static object Failed(int playbackId, bool isFileUnreadable) => new { type = "failed", playbackId, isFileUnreadable };

    public static object Press(MediaButton button) => new { type = "press", button };
}
