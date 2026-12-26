namespace BiblePlanner.Client.Verses;

/// <param name="VerseNumbers">As every app writes them, like "1-3, 5".</param>
/// <param name="Presets">The ones this person can use.</param>
/// <param name="ActiveColorKey">Null unless every selected verse has the same color.</param>
/// <param name="PhraseQuote">Null while whole verses are selected.</param>
public sealed record VerseSelectionState(
    string BookId,
    int ChapterNumber,
    string VerseNumbers,
    int VerseCount,
    IReadOnlyList<HighlightColorState> Presets,
    IReadOnlyList<HighlightColorState> CustomColors,
    string? ActiveColorKey,
    bool IsSaved,
    bool HasNote,
    string? PhraseQuote);

/// <param name="Text">What there is to copy.</param>
public sealed record VerseSelectionAction(string Type, string Text);

/// <param name="Quote">The passage's text, empty until it loads.</param>
public sealed record VerseNoteState(
    string BookId,
    int ChapterNumber,
    string VerseNumbers,
    string Quote,
    bool IsPhraseQuote,
    string Text,
    bool IsSaveEnabled,
    bool IsExisting,
    bool IsConfirmingDelete);

/// <param name="Reference">Empty until the passage loads.</param>
public sealed record ShareVerseState(string Reference, bool IsReady);

/// <param name="Text">What there is to share.</param>
public sealed record ShareVerseAction(string Type, string Text);
