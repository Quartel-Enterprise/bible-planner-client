using BiblePlanner.Client.App;
using BiblePlanner.Client.Localization;

namespace BiblePlanner.Client.Verses;

/// <param name="VerseNumbers">As every app writes them, like "1-3, 5".</param>
/// <param name="LockedColorKeys">The presets only Pro can use.</param>
/// <param name="CanCreateColors">Whether the picker opens, instead of leading to the paywall.</param>
/// <param name="Picker">Null while no color is being made.</param>
/// <param name="ActiveColorKey">Null unless every selected verse has the same color.</param>
/// <param name="PhraseQuote">Null while whole verses are selected.</param>
public sealed record VerseSelectionState(
    string BookId,
    int ChapterNumber,
    string VerseNumbers,
    int VerseCount,
    IReadOnlyList<HighlightColorState> Presets,
    IReadOnlyList<string> LockedColorKeys,
    IReadOnlyList<HighlightColorState> CustomColors,
    bool CanCreateColors,
    ColorPickerState? Picker,
    string? ActiveColorKey,
    bool IsSaved,
    bool HasNote,
    string? PhraseQuote);

/// <summary>What a removed color left behind.</summary>
public sealed record DeleteColorAction(string Type, bool KeptHighlights)
{
    public AppNotice ToNotice(AppStrings strings) => AppNotice.Success(
        strings.Get(KeptHighlights ? "delete_highlight_color_removed_kept" : "delete_highlight_color_removed"));
}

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
