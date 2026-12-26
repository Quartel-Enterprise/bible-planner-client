namespace BiblePlanner.Client.Days;

/// <summary>Loaded is null while the day loads.</summary>
public sealed record DayScreenState(LoadedDayState? Loaded);

/// <param name="DayIndex">The day's number in the whole plan.</param>
/// <param name="ReadDate">When the day was completed, in the device's time.</param>
/// <param name="DatePicker">What the completed date's editor starts from; null while it is closed.</param>
public sealed record LoadedDayState(
    int DayIndex,
    int WeekNumber,
    bool IsRead,
    DateOnly? PlannedReadDate,
    DateTime? ReadDate,
    int CompletedPassagesCount,
    int TotalPassagesCount,
    string Notes,
    IReadOnlyList<PassageRowState> Passages,
    DatePickerState? DatePicker);

/// <summary>A chapter of the day, or a whole book when ChapterNumber is null.</summary>
public sealed record PassageRowState(string BookId, int? ChapterNumber, int? StartVerse, int? EndVerse, bool IsRead);

public sealed record DatePickerState(DateOnly InitialDate, int InitialHour, int InitialMinute, DateOnly LatestDate);
