using BiblePlanner.Client.App;
using BiblePlanner.Client.Localization;
using BiblePlanner.Client.Reader;

namespace BiblePlanner.Client.Listening;

/// <summary>Why a chapter can't play, and what solves it: empty for nothing to do but wait.</summary>
public sealed record ListeningProblem(string Title, string Body, string Action);

internal static class ListeningTexts
{
    /// <summary>Null while nothing is wrong.</summary>
    public static ListeningProblem? ProblemOf(ListeningSessionState session, AppTexts texts)
    {
        var strings = texts.Strings;
        ListeningProblem Of(string name, string action = "") => new(
            strings.Get($"read_listening_{name}_title", session.Version),
            strings.Get($"read_listening_{name}_body"),
            action == "" ? "" : strings.Get($"read_listening_{action}"));
        return session switch
        {
            { Status: ListeningStatus.NEEDS_CONNECTION } => Of("no_connection", "retry"),
            { Status: ListeningStatus.NEEDS_SIGN_IN } => Of("sign_in", "sign_in"),
            { Status: ListeningStatus.VERSION_UNAVAILABLE } => Of("version_unavailable"),
            { Status: ListeningStatus.AUDIO_UNAVAILABLE } => Of("audio_unavailable", "retry"),
            { Status: ListeningStatus.NARRATION_PAUSED } => Of("narration_paused"),
            { Status: ListeningStatus.LIMIT_REACHED } => Of("limit_reached"),
            { Status: ListeningStatus.NEXT_LOCKED, LockedChapter: { } locked } => new ListeningProblem(
                strings.Get("read_listening_locked_title", NameOf(locked, texts)),
                strings.Get("read_listening_locked_body"),
                strings.Get("read_listening_unlock")),
            _ => null,
        };
    }

    /// <summary>How the chapter goes, in a line.</summary>
    public static string ProgressOf(ListeningSessionState session, AppStrings strings) => session switch
    {
        { Status: ListeningStatus.PREPARING } => strings.Get("read_listening_preparing"),
        { Status: ListeningStatus.INTERRUPTED } => strings.Get("read_listening_interrupted_title"),
        { Status: ListeningStatus.FINISHED } => strings.Get("read_listening_mini_finished"),
        { Status: ListeningStatus.PAUSED, VerseCount: 0 } => strings.Get("read_listening_mini_not_loaded"),
        { Status: ListeningStatus.PAUSED } => strings.Get("read_listening_mini_paused", session.Remaining),
        { Day: { } day } => strings.Get("read_listening_mini_day", day.Chapter, day.ChapterCount, session.Remaining),
        _ => strings.Get("read_listening_mini_playing", session.Version, session.Remaining),
    };

    public static bool IsPlaying(ListeningSessionState session) =>
        session.Status is ListeningStatus.PLAYING or ListeningStatus.PREPARING;

    public static string NameOf(ChapterLinkState chapter, AppTexts texts) =>
        $"{texts.BookName(chapter.BookId)} {chapter.ChapterNumber}";

    /// <summary>The chapter, with the verse being read once there is one.</summary>
    public static string PlaceOf(ListeningSessionState session, AppTexts texts) => session.VerseNumber is { } verse
        ? texts.Reference(session.BookId, session.ChapterNumber, $"{verse}")
        : NameOf(new ChapterLinkState(session.BookId, session.ChapterNumber), texts);
}
