using BiblePlanner.Client.App;
using BiblePlanner.Client.Verses;

namespace BiblePlanner.Client.Annotations;

public sealed record PhraseItem(string Quote, HighlightColor? Color);

/// <summary>A passage with what was marked on it.</summary>
public sealed class AnnotationModel(string key) : Observable
{
    private string _title = "";
    private string _version = "";
    private string _text = "";
    private string _note = "";
    private string _handwritten = "";
    private string _openName = "";
    private string _moreName = "";
    private HighlightColor? _color;
    private bool _isSaved;
    private bool _hasNote;
    private IReadOnlyList<PhraseItem> _phrases = [];

    public string Key { get; } = key;
    public string Title { get => _title; private set => Set(ref _title, value); }
    public string Version { get => _version; private set => Set(ref _version, value); }

    /// <summary>The verses' text, empty when the phrases stand for it.</summary>
    public string Text { get => _text; private set => Set(ref _text, value); }

    public string Note { get => _note; private set => Set(ref _note, value); }

    /// <summary>Says the note has something written by hand, empty otherwise.</summary>
    public string Handwritten { get => _handwritten; private set => Set(ref _handwritten, value); }

    /// <summary>What a screen reader says for the passage.</summary>
    public string OpenName { get => _openName; private set => Set(ref _openName, value); }

    public string MoreName { get => _moreName; private set => Set(ref _moreName, value); }

    /// <summary>The color of its verses, or of its first phrase.</summary>
    public HighlightColor? Color { get => _color; private set => Set(ref _color, value); }

    public bool IsSaved { get => _isSaved; private set => Set(ref _isSaved, value); }
    public bool HasNote { get => _hasNote; private set => Set(ref _hasNote, value); }
    public IReadOnlyList<PhraseItem> Phrases { get => _phrases; private set => Set(ref _phrases, value); }

    internal void Update(AnnotationItemState item, AppTexts texts)
    {
        PhraseItem[] phrases = [.. item.Phrases.Select(phrase => new PhraseItem(phrase.Quote, HighlightColor.From(phrase.Color)))];
        if (!Phrases.SequenceEqual(phrases)) Phrases = phrases;
        Title = texts.Reference(item.BookId, item.ChapterNumber, item.VerseNumbers);
        Version = item.VersionAbbreviation;
        Text = phrases.Length == 0 ? item.Text.Trim() : "";
        Note = AppTexts.Quoted(item.Note ?? "");
        Handwritten = item.IsHandwritten ? texts.Strings.Get("annotations_handwritten_note") : "";
        Color = item.Color is { } color ? HighlightColor.From(color) : phrases.FirstOrDefault()?.Color;
        IsSaved = item.IsSaved;
        HasNote = item.Note is not null;
        string[] parts = [Title, Version, Text, .. phrases.Select(phrase => phrase.Quote), Note, Handwritten];
        OpenName = string.Join(", ", parts.Where(part => part != ""));
        MoreName = $"{texts.Strings.Get("annotations_more_options")}, {Title}";
    }
}
