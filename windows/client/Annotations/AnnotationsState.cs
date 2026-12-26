using BiblePlanner.Client.Verses;

namespace BiblePlanner.Client.Annotations;

/// <param name="Content">Null while the annotations load.</param>
/// <param name="PendingRemoval">Null while nothing is asked to be removed.</param>
public sealed record AnnotationsState(
    string SearchQuery,
    bool IsRangePickerOpen,
    PendingRemovalState? PendingRemoval,
    AnnotationsContentState? Content);

/// <param name="VerseNumbers">As every app writes them, like "1-3, 5".</param>
public sealed record PendingRemovalState(string BookId, int ChapterNumber, string VerseNumbers);

/// <param name="RangeStart">Null until a range is applied.</param>
/// <param name="Today">No date after it can be in the range.</param>
public sealed record AnnotationsContentState(
    int TotalCount,
    int ShownCount,
    IReadOnlyList<TypeFilterState> Types,
    IReadOnlyList<ColorFilterState> Colors,
    IReadOnlyList<BookFilterState> Books,
    IReadOnlyList<PeriodFilterState> Periods,
    DateOnly? RangeStart,
    DateOnly? RangeEnd,
    DateOnly Today,
    bool HasActiveFilters,
    IReadOnlyList<AnnotationGroupState> Groups,
    IReadOnlyList<OtherVersionState> OtherVersions);

public enum AnnotationTypeFilter
{
    ALL,
    HIGHLIGHTS,
    SAVED,
    NOTES,
}

public enum AnnotationPeriod
{
    ANY,
    TODAY,
    LAST_7_DAYS,
    LAST_30_DAYS,
    CUSTOM,
}

public sealed record TypeFilterState(AnnotationTypeFilter Type, bool IsSelected);

public sealed record ColorFilterState(HighlightColorState Color, int Count, bool IsSelected);

/// <param name="BookId">Null for every book.</param>
public sealed record BookFilterState(string? BookId, int Count, bool IsSelected);

public sealed record PeriodFilterState(AnnotationPeriod Period, int Count, bool IsSelected);

public sealed record OtherVersionState(string Id, string Abbreviation, int Count);

public enum AnnotationGroupKind
{
    Today,
    Yesterday,
    Month,
}

/// <param name="Month">From 1 to 12, null for the days with a name.</param>
/// <param name="Year">Null for a month of the current one.</param>
public sealed record AnnotationGroupState(
    AnnotationGroupKind Kind,
    int? Month,
    int? Year,
    IReadOnlyList<AnnotationItemState> Items);

/// <param name="Text">Empty when the version isn't downloaded.</param>
/// <param name="Note">Null without one, and empty in one only written by hand.</param>
/// <param name="Phrases">Empty when only whole verses are highlighted.</param>
public sealed record AnnotationItemState(
    string Key,
    string BookId,
    int ChapterNumber,
    string VerseNumbers,
    string VersionAbbreviation,
    string Text,
    HighlightColorState? Color,
    bool IsSaved,
    string? Note,
    bool IsHandwritten,
    IReadOnlyList<AnnotationPhraseState> Phrases);

public sealed record AnnotationPhraseState(string Quote, HighlightColorState Color);

public sealed record AnnotationsAction(string Type)
{
    public const string Removed = "removed";
}
