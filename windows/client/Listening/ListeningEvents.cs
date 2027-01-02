namespace BiblePlanner.Client.Listening;

/// <summary>What the bar and the player send the shared code, as the bridge reads it.</summary>
public static class ListeningEvents
{
    public static readonly object Open = new { type = "open" };
    public static readonly object PlayPause = new { type = "playPause" };
    public static readonly object PreviousVerse = new { type = "previousVerse" };
    public static readonly object NextVerse = new { type = "nextVerse" };
    public static readonly object PreviousChapter = new { type = "previousChapter" };
    public static readonly object NextChapter = new { type = "nextChapter" };

    /// <summary>Does what solves why the chapter can't play: signing in, or trying again.</summary>
    public static readonly object Solve = new { type = "solve" };

    public static readonly object Unlock = new { type = "unlock" };

    /// <summary>What the button under the reason a chapter doesn't play does: unlocking the next one, or solving it.</summary>
    public static object ActOn(ListeningSessionState? session) =>
        session?.Status == ListeningStatus.NEXT_LOCKED ? Unlock : Solve;

    /// <summary>Stops listening.</summary>
    public static readonly object Close = new { type = "close" };

    /// <summary>Leaves the player, which goes on in the bar.</summary>
    public static readonly object Back = new { type = "back" };

    public static readonly object DismissFinished = new { type = "dismissFinished" };

    /// <param name="fraction">From 0 to 1.</param>
    public static object Seek(double fraction) => new { type = "seek", fraction };

    /// <param name="seconds">Back when negative.</param>
    /// <param name="isRepeat">Whether the key is being held.</param>
    public static object SkipBy(int seconds, bool isRepeat) => new { type = "skipBy", seconds, isRepeat };

    public static object SetSpeed(double speed) => new { type = "setSpeed", speed };

    public static object SetSleepTimer(SleepTimerOption option) => new { type = "setSleepTimer", option };

    public static object SetAutoNext(bool isOn) => new { type = "setAutoNext", isOn };

    public static object SetWordHighlight(bool isOn) => new { type = "setWordHighlight", isOn };

    public static object Listen(string bookId, int chapterNumber) => new { type = "listen", bookId, chapterNumber };
}
