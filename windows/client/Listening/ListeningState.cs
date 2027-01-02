using BiblePlanner.Client.Reader;

namespace BiblePlanner.Client.Listening;

public enum ListeningStatus
{
    PREPARING,
    PLAYING,
    PAUSED,
    INTERRUPTED,
    NEEDS_CONNECTION,
    NEEDS_SIGN_IN,
    VERSION_UNAVAILABLE,
    AUDIO_UNAVAILABLE,
    NARRATION_PAUSED,
    LIMIT_REACHED,
    NEXT_LOCKED,
    FINISHED,
}

public enum ListeningWordTarget
{
    CHAPTER_BOOK,
    CHAPTER_NUMBER,
    HEADING,
    VERSE,
}

/// <summary>The word being read, by its place in the verse or its heading; the chapter's title has none.</summary>
public sealed record ListeningWordState(ListeningWordTarget Target, int Start, int End);

/// <summary>Which of today's chapters is playing, from 1.</summary>
public sealed record ListeningDayState(int Chapter, int ChapterCount);

/// <summary>A chapter being listened to.</summary>
/// <param name="Progress">From 0 to 1.</param>
/// <param name="VersionId">The one being read, whose text the word's place is in.</param>
/// <param name="Day">Null outside of today's reading.</param>
/// <param name="LockedChapter">The one that has to be unlocked to go on.</param>
public sealed record ListeningSessionState(
    string BookId,
    int ChapterNumber,
    int? VerseNumber,
    string? VerseText,
    ListeningWordState? Word,
    int VerseIndex,
    int VerseCount,
    ListeningStatus Status,
    double Progress,
    string Elapsed,
    string Remaining,
    string Total,
    string VersionId,
    string Version,
    ListeningDayState? Day,
    ChapterLinkState? LockedChapter);

/// <summary>The bar under every page, with no session while nothing plays.</summary>
public sealed record MiniPlayerState(ListeningSessionState? Session);

/// <summary>What happens once while listening.</summary>
public sealed record MiniPlayerAction(string Type)
{
    public const string SleepTimerEnded = "sleepTimerEnded";
}

public enum SleepTimerOption
{
    OFF,
    FIFTEEN_MINUTES,
    THIRTY_MINUTES,
    END_OF_CHAPTER,
}

/// <param name="Remaining">Null when nothing counts down.</param>
public sealed record SleepTimerState(SleepTimerOption Option, string? Remaining);

/// <summary>A key that skips.</summary>
/// <param name="Key">Named as the episode player's are.</param>
/// <param name="Seconds">Back when negative.</param>
public sealed record SkipKeyState(string Key, int Seconds);

/// <param name="CanSkip">Whether there is a position to skip from.</param>
public sealed record PlayerState(
    ListeningSessionState? Session,
    ChapterLinkState? Previous,
    ChapterLinkState? Next,
    double Speed,
    IReadOnlyList<double> Speeds,
    SleepTimerState SleepTimer,
    bool IsAutoNextOn,
    bool IsWordHighlightOn,
    bool CanSkip,
    IReadOnlyList<SkipKeyState> SkipKeys);

/// <summary>What the reader follows of the voice.</summary>
/// <param name="FinishedChapter">One heard to its end and not marked as read yet.</param>
/// <param name="PlayingChapter">The one already playing after it.</param>
public sealed record ReaderListeningState(
    bool IsAvailable,
    ListeningSessionState? Session,
    ChapterLinkState? FinishedChapter,
    ChapterLinkState? PlayingChapter);
