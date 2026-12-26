namespace BiblePlanner.Client.Dialogs;

/// <summary>InitialDate is null while it loads.</summary>
public sealed record StartDateState(DateOnly? InitialDate);

/// <summary>IsSignedIn is null once the question was answered.</summary>
public sealed record DeleteProgressState(DeleteProgressStatus Status, bool? IsSignedIn);

public enum DeleteProgressStatus
{
    Asking,
    Deleting,
    Deleted,
}

public sealed record NotesLimitState(int MaxFreeNotesAmount, NotesLimitType Type);

public enum NotesLimitType
{
    DAY,
    VERSE,
}

/// <summary>A dialog that only asks says it opened with a state of nothing.</summary>
public sealed record EmptyState;
