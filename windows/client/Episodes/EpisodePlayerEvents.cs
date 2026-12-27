using BiblePlanner.Client.Listening;

namespace BiblePlanner.Client.Episodes;

/// <summary>What the episode's player sends the shared code, as the bridge reads it.</summary>
public static class EpisodePlayerEvents
{
    public static readonly object PlayPause = new { type = "playPause" };
    public static readonly object SkipBackward = new { type = "skipBackward" };
    public static readonly object SkipForward = new { type = "skipForward" };
    public static readonly object Retry = new { type = "retry" };
    public static readonly object Replay = new { type = "replay" };
    public static readonly object PreviousEpisode = new { type = "previousEpisode" };
    public static readonly object NextEpisode = new { type = "nextEpisode" };
    public static readonly object CancelCountdown = new { type = "cancelCountdown" };
    public static readonly object OpenShortcutList = new { type = "openShortcutList" };
    public static readonly object DismissShortcutList = new { type = "dismissShortcutList" };
    public static readonly object Back = new { type = "back" };

    public static object Seek(double positionSeconds) => new { type = "seek", positionSeconds };

    public static object OpenEpisode(int episodeNumber) => new { type = "openEpisode", episodeNumber };

    public static object OpenLine(int lineNumber) => new { type = "openLine", lineNumber };

    public static object OpenPart(int lineNumber) => new { type = "openPart", lineNumber };

    public static object OpenReference(string reference) => new { type = "openReference", reference };

    public static object SetAudioOnly(bool isOn) => new { type = "setAudioOnly", isOn };

    public static object SetTranscriptOpen(bool isOn) => new { type = "setTranscriptOpen", isOn };

    public static object SetSubtitles(bool isOn) => new { type = "setSubtitles", isOn };

    public static object SetSpeakerNames(bool isOn) => new { type = "setSpeakerNames", isOn };

    public static object SetAutoPlay(bool isOn) => new { type = "setAutoPlay", isOn };

    public static object SetTheater(bool isOn) => new { type = "setTheater", isOn };

    public static object SelectLanguage(string locale) => new { type = "selectLanguage", locale };

    public static object SetSpeed(float speed) => new { type = "setSpeed", speed, source = "PRESET" };

    public static object SetSleepTimer(SleepTimerOption option) => new { type = "setSleepTimer", option };

    public static object Vote(EpisodeVote vote) => new { type = "vote", vote };

    public static object SetFinished(int episodeNumber, bool isFinished) =>
        new { type = "setFinished", episodeNumber, isFinished };

    public static object Download(int episodeNumber) => new { type = "download", episodeNumber };

    public static object CancelDownload(int episodeNumber) => new { type = "cancelDownload", episodeNumber };

    public static object DeleteDownload(int episodeNumber) => new { type = "deleteDownload", episodeNumber };

    public static object LinkCopied(bool hasStartTime) => new { type = "linkCopied", hasStartTime };

    public static object PressShortcut(PlayerShortcut shortcut, bool isRepeat) =>
        new { type = "pressShortcut", shortcut, isRepeat };

    public static object PressPercent(int percent) => new { type = "pressPercent", percent };

    public static object Celebrated(int episodeCount) => new { type = "celebrated", episodeCount };

    public static object SetShown(bool isShown) => new { type = "setShown", isShown };

    public static object SetVisible(bool isVisible) => new { type = "setVisible", isVisible };
}
