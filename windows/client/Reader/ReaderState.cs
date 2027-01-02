using BiblePlanner.Client.Connection;
using BiblePlanner.Client.Verses;
using BiblePlanner.Client.Versions;

namespace BiblePlanner.Client.Reader;

/// <param name="BookId">The chapter the reader was opened on, which Previous and Next are around.</param>
/// <param name="VersionAbbreviation">Null while the selected version loads.</param>
/// <param name="Chapters">One, or several while reading vertically.</param>
/// <param name="MissingChapter">Set when the chapter isn't on this device.</param>
/// <param name="Focus">The verses to scroll to once.</param>
/// <param name="CompletedDay">The day whose study a banner suggests, by the number its screen opens with.</param>
public sealed record ReaderState(
    string BookId,
    int ChapterNumber,
    bool IsChapterRead,
    ChapterLinkState? Previous,
    ChapterLinkState? Next,
    string? VersionAbbreviation,
    ReaderContent Content,
    IReadOnlyList<ReaderChapterState> Chapters,
    MissingChapterState? MissingChapter,
    ReaderSettingsState Settings,
    bool IsLoadingPreviousChapter,
    bool IsLoadingNextChapter,
    bool IsOpeningStudy,
    VerseFocusState? Focus,
    int? CompletedDay);

public enum ReaderContent
{
    Loading,
    Loaded,
    Failed,
    ChapterMissing,
}

public sealed record ChapterLinkState(string BookId, int ChapterNumber);

/// <param name="FreeStudiesLeft">Null while it isn't known, and when the chapter's study takes none of them.</param>
public sealed record ReaderChapterState(
    string BookId,
    int ChapterNumber,
    string VersionId,
    bool IsRead,
    int? FreeStudiesLeft,
    IReadOnlyList<VerseState> Verses);

/// <param name="Heading">The title of the section the verse starts.</param>
/// <param name="Highlight">The color of the whole verse, which the ranges are painted over.</param>
/// <param name="SelectedPhrase">What the selected phrase takes of the verse.</param>
/// <param name="NoteIcon">On the first verse a note covers.</param>
public sealed record VerseState(
    int Number,
    string? Heading,
    string Text,
    bool IsSelected,
    HighlightColorState? Highlight,
    IReadOnlyList<HighlightRangeState> HighlightRanges,
    PhraseSpanState? SelectedPhrase,
    NoteIcon NoteIcon);

/// <summary>Offsets into the verse's text, the end left out.</summary>
public sealed record HighlightRangeState(int Start, int End, HighlightColorState Color);

/// <summary>Offsets into the verse's text, the end left out.</summary>
public sealed record PhraseSpanState(int Start, int End);

public enum NoteIcon
{
    None,
    Text,
    Handwritten,
}

/// <param name="VersionName">Empty while the versions couldn't be loaded.</param>
/// <param name="IsStalled">Whether the download goes on with nothing to show for it, as without a connection.</param>
/// <param name="Problem">What keeps the version from downloading; null while nothing does.</param>
/// <param name="CanReadDownloaded">Whether another version has the text here.</param>
/// <param name="IsResumedWhenFixed">A download that failed goes on by itself; one paused or never asked for waits.</param>
public sealed record MissingChapterState(
    string VersionName,
    DownloadState Download,
    long? SizeInBytes,
    bool IsStalled,
    ChapterProblemState? Problem,
    bool CanReadDownloaded,
    bool IsResumedWhenFixed);

/// <param name="Cause">Null for a computer with no room for the version.</param>
public sealed record ChapterProblemState(ConnectionCause? Cause);

/// <param name="Ruler">Null while the reading ruler is off.</param>
public sealed record ReaderSettingsState(
    double FontSize,
    ReaderFont Font,
    bool IsVerticalReadingEnabled,
    bool IsNoteIconEnabled,
    RulerState? Ruler);

/// <summary>How many lines the band lights, and whether it can take one less or one more.</summary>
public sealed record RulerState(int Lines, bool CanShrink, bool CanGrow);

public sealed record VerseFocusState(string BookId, int ChapterNumber, IReadOnlyList<int> VerseNumbers);

public enum ReaderFont
{
    LORA,
    LITERATA,
    GARAMOND,
    CRIMSON,
    BITTER,
    SYSTEM,
    NUNITO,
    ATKINSON,
    DYSLEXIC,
}

/// <param name="Fonts">In the order to show them.</param>
public sealed record AppearanceState(
    ReaderSettingsState Settings,
    double MinFontSize,
    double MaxFontSize,
    double FontSizeStep,
    IReadOnlyList<ReaderFont> Fonts);
