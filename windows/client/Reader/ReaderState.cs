using BiblePlanner.Client.Versions;

namespace BiblePlanner.Client.Reader;

/// <param name="BookId">The chapter the reader was opened on, which Previous and Next are around.</param>
/// <param name="VersionAbbreviation">Null while the selected version loads.</param>
/// <param name="Chapters">One, or several while reading vertically.</param>
/// <param name="MissingChapter">Set when the chapter isn't on this device.</param>
/// <param name="Focus">The verses to scroll to once.</param>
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
    VerseFocusState? Focus);

public enum ReaderContent
{
    Loading,
    Loaded,
    Failed,
    ChapterMissing,
}

public sealed record ChapterLinkState(string BookId, int ChapterNumber);

public sealed record ReaderChapterState(string BookId, int ChapterNumber, bool IsRead, IReadOnlyList<VerseState> Verses);

/// <param name="Heading">The title of the section the verse starts.</param>
public sealed record VerseState(int Number, string? Heading, string Text);

public sealed record MissingChapterState(string VersionName, DownloadState Download, long? SizeInBytes);

public sealed record ReaderSettingsState(double FontSize, ReaderFont Font, bool IsVerticalReadingEnabled);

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
