using BiblePlanner.Client.Connection;

namespace BiblePlanner.Client.Studies;

public enum StudyOfferKind
{
    /// <summary>It can be generated, but not what that takes from the free ones.</summary>
    Unknown,
    Generate,
    View,
    Locked,
}

/// <summary>A study not on screen yet.</summary>
/// <param name="RemainingFree">Null when it isn't known, or counts for nothing.</param>
public sealed record StudyOfferState(StudyOfferKind Kind, bool IsPro, int? RemainingFree, int? FreeLimit);

/// <param name="Cause">Null for a failure that has nothing to do with the connection.</param>
public sealed record StudyFailureState(ConnectionCause? Cause);

/// <summary>The day page's card.</summary>
/// <param name="Offer">Null while it loads.</param>
/// <param name="Phase">The step of the study being generated, from 0; null for none.</param>
public sealed record DayStudyCardState(StudyOfferState? Offer, int? Phase, bool IsOpening);

/// <summary>The page of a day's study, which shows the phase, the failure or the study, and the offer without them.</summary>
public sealed record DayStudyState(
    string? PassageLabel,
    StudyOfferState? Offer,
    int? Phase,
    StudyFailureState? Failure,
    DayStudyContentState? Study,
    bool IsOpening);

public sealed record DayStudyContentState(
    string Overview,
    IReadOnlyList<StudyEntryState> Chapters,
    IReadOnlyList<string> Takeaways,
    string Context,
    IReadOnlyList<StudyEntryState> Facts,
    IReadOnlyList<StudyEntryState> Questions);

/// <summary>A chapter and its summary, a fact and its value, or a question and its answer.</summary>
public sealed record StudyEntryState(string Title, string Text);

/// <summary>The page of a chapter's study; none of what it can show is set while it loads.</summary>
public sealed record ChapterStudyState(
    string BookId,
    int ChapterNumber,
    StudyOfferState? Offer,
    bool IsStarting,
    int? Phase,
    StudyFailureState? Failure,
    ChapterStudyContentState? Study);

public sealed record ChapterStudyContentState(
    string Summary,
    string Context,
    IReadOnlyList<OutlineSectionState> Outline,
    IReadOnlyList<string> PeopleAndPlaces,
    KeyVerseState? KeyVerse,
    IReadOnlyList<StudyReferenceState> References,
    IReadOnlyList<string> Questions);

public sealed record OutlineSectionState(int StartVerse, int EndVerse, string Title);

/// <param name="Text">Null when the selected version doesn't have the verse.</param>
public sealed record KeyVerseState(int StartVerse, int EndVerse, string Note, string? Text);

public sealed record StudyReferenceState(string BookId, int ChapterNumber, int StartVerse, int EndVerse);
