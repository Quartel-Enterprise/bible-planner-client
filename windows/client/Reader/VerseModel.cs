using BiblePlanner.Client.App;
using BiblePlanner.Client.Verses;

namespace BiblePlanner.Client.Reader;

/// <summary>A stretch of a verse's text with a color of its own; offsets into the text, the end left out.</summary>
public sealed record PaintedRange(int Start, int End, HighlightColor Color);

/// <summary>What is drawn on a verse's text.</summary>
/// <param name="Ranges">In the order to paint them, the whole verse's color first.</param>
/// <param name="Phrase">What the selected phrase takes of it.</param>
/// <param name="SpokenWord">The word a voice is reading.</param>
public sealed record VerseMarks(
    IReadOnlyList<PaintedRange> Ranges,
    PhraseSpanState? Phrase,
    bool IsSelected,
    PhraseSpanState? SpokenWord = null)
{
    public static readonly VerseMarks None = new([], null, false);

    public bool Equals(VerseMarks? other) => other is not null
                                             && Ranges.SequenceEqual(other.Ranges)
                                             && Phrase == other.Phrase
                                             && IsSelected == other.IsSelected
                                             && SpokenWord == other.SpokenWord;

    public override int GetHashCode() => HashCode.Combine(Ranges.Count, Phrase, IsSelected);
}

public sealed class VerseModel(VerseState verse, ReaderChapterModel chapter, ReaderStyle style) : Observable
{
    private bool _isFlashing;
    private bool _isBeingRead;
    private VerseMarks _marks = VerseMarks.None;
    private NoteIcon _noteIcon;
    private string _noteName = "";
    private string _name = "";

    public ReaderChapterModel Chapter { get; } = chapter;
    public int Number { get; } = verse.Number;
    public string Heading { get; } = verse.Heading ?? "";
    public string Text { get; } = verse.Text;
    public ReaderStyle Style { get; } = style;

    /// <summary>What a screen reader says for the number, which selects the verse.</summary>
    public string Name { get => _name; private set => Set(ref _name, value); }

    /// <summary>Whether a link just led here.</summary>
    public bool IsFlashing { get => _isFlashing; internal set => Set(ref _isFlashing, value); }

    /// <summary>Whether a voice is reading it.</summary>
    public bool IsBeingRead { get => _isBeingRead; private set => Set(ref _isBeingRead, value); }

    public VerseMarks Marks { get => _marks; private set => Set(ref _marks, value); }
    public NoteIcon NoteIcon { get => _noteIcon; private set => Set(ref _noteIcon, value); }

    /// <summary>What a screen reader says for the note's icon; empty without one.</summary>
    public string NoteName { get => _noteName; private set => Set(ref _noteName, value); }

    internal bool HasTextOf(VerseState state) =>
        Number == state.Number && Heading == (state.Heading ?? "") && Text == state.Text;

    /// <param name="word">The word being read, null when the voice doesn't say which.</param>
    internal void Read(PhraseSpanState? word)
    {
        IsBeingRead = true;
        // One of a text that changed since has no such word.
        Marks = Marks with { SpokenWord = word is { } spoken && spoken.End <= Text.Length ? spoken : null };
    }

    internal void StopReading()
    {
        IsBeingRead = false;
        Marks = Marks with { SpokenWord = null };
    }

    internal void Update(VerseState state, bool showsNoteIcon, AppTexts texts)
    {
        List<PaintedRange> ranges = [];
        void Paint(int start, int end, HighlightColorState color)
        {
            if (HighlightColor.From(color) is { } shown) ranges.Add(new PaintedRange(start, end, shown));
        }
        if (state.Highlight is { } highlight) Paint(0, Text.Length, highlight);
        foreach (var range in state.HighlightRanges) Paint(range.Start, range.End, range.Color);
        Marks = new VerseMarks(ranges, state.SelectedPhrase, state.IsSelected, Marks.SpokenWord);
        NoteIcon = showsNoteIcon ? state.NoteIcon : NoteIcon.None;
        var strings = texts.Strings;
        NoteName = NoteIcon switch
        {
            NoteIcon.Text => $"{strings.Get("read_open_verse_note")}, {Number}",
            NoteIcon.Handwritten => $"{strings.Get("read_open_handwritten_verse_note")}, {Number}",
            _ => "",
        };
        Name = state.IsSelected ? $"{Number}, {strings.Get("search_selected")}" : $"{Number}";
    }
}
