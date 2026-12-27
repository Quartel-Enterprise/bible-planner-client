using System.Collections.ObjectModel;
using BiblePlanner.Client.App;
using BiblePlanner.Client.Localization;

namespace BiblePlanner.Client.Verses;

public sealed class HighlightItem(string key, HighlightColor color, bool isCustom) : Observable
{
    private bool _isLocked;
    private string _name = "";
    private string _spokenName = "";
    private bool _isActive;

    public string Key { get; } = key;
    public HighlightColor Color { get; } = color;

    /// <summary>Whether the person made it, and can remove it.</summary>
    public bool IsCustom { get; } = isCustom;

    /// <summary>Whether picking it leads to the paywall.</summary>
    public bool IsLocked { get => _isLocked; private set => Set(ref _isLocked, value); }

    public string Name { get => _name; private set => Set(ref _name, value); }

    /// <summary>What a screen reader says for it.</summary>
    public string SpokenName { get => _spokenName; private set => Set(ref _spokenName, value); }

    /// <summary>Whether every selected verse has it; picking it again takes it off them.</summary>
    public bool IsActive { get => _isActive; private set => Set(ref _isActive, value); }

    internal void Update(string name, bool isActive, string selected, bool isLocked, string proOnly)
    {
        (Name, IsActive, IsLocked) = (isLocked ? $"{name}, {proOnly}" : name, isActive, isLocked);
        SpokenName = isActive ? $"{Name}, {selected}" : Name;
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
    private bool _isPickerLocked;
    private string _hint = "";
    private string _pickerName = "";

    public ColorPickerModel Picker { get; } = new(send);

    /// <summary>Whether making a color leads to the paywall.</summary>
    public bool IsPickerLocked { get => _isPickerLocked; private set => Set(ref _isPickerLocked, value); }

    /// <summary>What a screen reader says for the button that makes a color.</summary>
    public string PickerName { get => _pickerName; private set => Set(ref _pickerName, value); }

    /// <summary>How a color is removed, empty without one to remove.</summary>
    public string Hint { get => _hint; private set => Set(ref _hint, value); }

    /// <summary>The passage, like "Genesis 1:1-3".</summary>
    public string Title { get => _title; private set => Set(ref _title, value); }

    /// <summary>The selected phrase, empty while whole verses are.</summary>
    public string Phrase { get => _phrase; private set => Set(ref _phrase, value); }

    /// <summary>What goes from the phrase to its whole verses.</summary>
    public string WholeVersesText { get => _wholeVersesText; private set => Set(ref _wholeVersesText, value); }

    public ObservableCollection<HighlightItem> Colors { get; } = [];
    public bool IsSaved { get => _isSaved; private set => Set(ref _isSaved, value); }
    public string SaveText { get => _saveText; private set => Set(ref _saveText, value); }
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

    public Task HighlightAsync(HighlightItem color) =>
        send(color.IsLocked ? VerseSelectionEvents.OpenLockedColor : VerseSelectionEvents.Highlight(color.Key));

    public Task RemoveAsync(HighlightItem color) =>
        color.IsCustom ? send(VerseSelectionEvents.RemoveColor(color.Key)) : Task.CompletedTask;

    public Task OpenPickerAsync() => send(VerseSelectionEvents.OpenPicker);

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
        Phrase = AppTexts.Quoted(state.PhraseQuote ?? "");
        WholeVersesText = strings.GetPlural("verse_selection_whole_verses", state.VerseCount);
        IsSaved = state.IsSaved;
        SaveText = strings.Get(state.IsSaved ? "verse_selection_saved" : "verse_selection_save");
        NoteText = strings.Get(state.HasNote ? "verse_selection_view_note" : "verse_selection_add_note");
        DrawColors(state, strings);
        IsPickerLocked = !state.CanCreateColors;
        var pickerName = strings.Get("verse_selection_custom_color");
        PickerName = IsPickerLocked ? $"{pickerName}, {strings.Get("share_verse_pro_only")}" : pickerName;
        Hint = state.CustomColors.Count == 0 ? "" : strings.Get("windows_custom_color_hint");
        Picker.Update(state.Picker, strings);
    }

    private void DrawColors(VerseSelectionState state, AppStrings strings)
    {
        // One the shared code adds later has no color here.
        HighlightColorState[] shown =
            [.. state.Presets.Concat(state.CustomColors).Where(color => HighlightColor.From(color) is not null)];
        var colors = shown.ToDictionary(color => color.Key, color => HighlightColor.From(color)!.Value);
        Colors.Match(
            [.. shown.Select(color => color.Key)],
            item => item.Key,
            key => new HighlightItem(key, colors[key], state.CustomColors.Any(color => color.Key == key)));
        var (selected, proOnly) = (strings.Get("search_selected"), strings.Get("share_verse_pro_only"));
        for (var i = 0; i < Colors.Count; i++)
        {
            var key = Colors[i].Key;
            var number = state.CustomColors.TakeWhile(color => color.Key != key).Count() + 1;
            var name = strings.GetOrNull($"annotations_color_{key}")
                       ?? $"{strings.Get("verse_selection_custom_color")} {number}";
            Colors[i].Update(name, key == state.ActiveColorKey, selected, state.LockedColorKeys.Contains(key), proOnly);
        }
    }
}
