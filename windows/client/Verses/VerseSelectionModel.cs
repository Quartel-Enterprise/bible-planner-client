using System.Collections.ObjectModel;
using BiblePlanner.Client.App;
using BiblePlanner.Client.Localization;

namespace BiblePlanner.Client.Verses;

public sealed class HighlightItem(string key, HighlightColor color) : Observable
{
    private string _name = "";
    private string _spokenName = "";
    private bool _isActive;

    public string Key { get; } = key;
    public HighlightColor Color { get; } = color;
    public string Name { get => _name; private set => Set(ref _name, value); }

    /// <summary>What a screen reader says for it.</summary>
    public string SpokenName { get => _spokenName; private set => Set(ref _spokenName, value); }

    /// <summary>Whether every selected verse has it; picking it again takes it off them.</summary>
    public bool IsActive { get => _isActive; private set => Set(ref _isActive, value); }

    internal void Update(string name, bool isActive, string selected)
    {
        Name = name;
        IsActive = isActive;
        SpokenName = isActive ? $"{name}, {selected}" : name;
    }
}

/// <summary>The selected verses, or phrase, and what can be done with them.</summary>
public sealed class VerseSelectionModel(Func<object, Task> send) : Observable
{
    private readonly LeaveOnce _leave = new(send, VerseSelectionEvents.Close, TimeProvider.System);
    private VerseSelectionState? _state;
    private AppTexts? _texts;
    private string _title = "";
    private string _phrase = "";
    private string _wholeVersesText = "";
    private string _saveText = "";
    private string _noteText = "";
    private bool _isSaved;
    private bool _hasNote;

    /// <summary>The passage, like "Genesis 1:1-3".</summary>
    public string Title { get => _title; private set => Set(ref _title, value); }

    /// <summary>The selected phrase, empty while whole verses are.</summary>
    public string Phrase { get => _phrase; private set => Set(ref _phrase, value); }

    /// <summary>What goes from the phrase to its whole verses.</summary>
    public string WholeVersesText { get => _wholeVersesText; private set => Set(ref _wholeVersesText, value); }

    public ObservableCollection<HighlightItem> Colors { get; } = [];
    public bool IsSaved { get => _isSaved; private set => Set(ref _isSaved, value); }
    public string SaveText { get => _saveText; private set => Set(ref _saveText, value); }
    public bool HasNote { get => _hasNote; private set => Set(ref _hasNote, value); }
    public string NoteText { get => _noteText; private set => Set(ref _noteText, value); }

    public void UpdateTexts(AppTexts texts)
    {
        _texts = texts;
        Draw();
    }

    public void Update(VerseSelectionState state)
    {
        _state = state;
        Draw();
    }

    public Task HighlightAsync(HighlightItem color) => send(VerseSelectionEvents.Highlight(color.Key));

    public Task SelectWholeVersesAsync() => send(VerseSelectionEvents.SelectWholeVerses);

    public Task ToggleSavedAsync() => send(VerseSelectionEvents.ToggleSaved);

    public Task OpenNoteAsync() => send(VerseSelectionEvents.OpenNote);

    public Task ShareAsync() => send(VerseSelectionEvents.Share);

    public Task CopyAsync() => send(VerseSelectionEvents.Copy);

    public Task CloseAsync() => _leave.LeaveAsync();

    private void Draw()
    {
        if (_state is not { } state || _texts is not { } texts) return;
        var strings = texts.Strings;
        Title = texts.Reference(state.BookId, state.ChapterNumber, state.VerseNumbers);
        Phrase = state.PhraseQuote is { } quote ? $"“{quote}”" : "";
        WholeVersesText = strings.GetPlural("verse_selection_whole_verses", state.VerseCount);
        IsSaved = state.IsSaved;
        SaveText = strings.Get(state.IsSaved ? "verse_selection_saved" : "verse_selection_save");
        HasNote = state.HasNote;
        NoteText = strings.Get(state.HasNote ? "verse_selection_view_note" : "verse_selection_add_note");
        DrawColors(state, strings);
    }

    private void DrawColors(VerseSelectionState state, AppStrings strings)
    {
        // One the shared code adds later has no color here.
        HighlightColorState[] shown =
            [.. state.Presets.Concat(state.CustomColors).Where(color => HighlightColor.From(color) is not null)];
        var colors = shown.ToDictionary(color => color.Key, color => HighlightColor.From(color)!.Value);
        Colors.Match([.. shown.Select(color => color.Key)], item => item.Key, key => new HighlightItem(key, colors[key]));
        var selected = strings.Get("search_selected");
        for (var i = 0; i < Colors.Count; i++)
        {
            var key = Colors[i].Key;
            var number = state.CustomColors.TakeWhile(color => color.Key != key).Count() + 1;
            var name = strings.GetOrNull($"annotations_color_{key}")
                       ?? $"{strings.Get("verse_selection_custom_color")} {number}";
            Colors[i].Update(name, key == state.ActiveColorKey, selected);
        }
    }
}
