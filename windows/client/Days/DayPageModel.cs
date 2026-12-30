using System.Collections.ObjectModel;
using BiblePlanner.Client.App;
using BiblePlanner.Client.ReadingPlan;

namespace BiblePlanner.Client.Days;

/// <summary>A day of the plan: draws nothing, only turns the shared state into what the page binds to.</summary>
public sealed class DayPageModel(Func<object, Task> send) : Observable
{
    private readonly EchoedText _echoedNotes = new();
    private LoadedDayState? _state;
    private AppTexts? _texts;
    private bool _isLoaded;
    private bool _isRead;
    private string _title = "";
    private string _week = "";
    private string _progress = "";
    private string _toggleText = "";
    private string _plannedDate = "";
    private string _completedDate = "";
    private string _notes = "";

    /// <summary>The completed date's editor opened (what it starts from) or closed (null).</summary>
    public event Action<DatePickerState?>? DatePickerChanged;

    public ObservableCollection<PassageModel> Passages { get; } = [];
    public bool IsLoaded { get => _isLoaded; private set => Set(ref _isLoaded, value); }
    public bool IsRead { get => _isRead; private set => Set(ref _isRead, value); }
    public string Title { get => _title; private set => Set(ref _title, value); }
    public string Week { get => _week; private set => Set(ref _week, value); }
    public string Progress { get => _progress; private set => Set(ref _progress, value); }
    public string ToggleText { get => _toggleText; private set => Set(ref _toggleText, value); }

    /// <summary>Empty when the plan has no start date.</summary>
    public string PlannedDate { get => _plannedDate; private set => Set(ref _plannedDate, value); }

    /// <summary>Empty until the day is read.</summary>
    public string CompletedDate { get => _completedDate; private set => Set(ref _completedDate, value); }

    public string Notes { get => _notes; private set => Set(ref _notes, value); }

    public void UpdateTexts(AppTexts texts)
    {
        _texts = texts;
        Draw();
    }

    public void Update(DayScreenState state)
    {
        var picker = _state?.DatePicker;
        _state = state.Loaded;
        if (_state is not null) _echoedNotes.Sync(_state.Notes);
        Draw();
        // Only its opening and closing: a state that arrives while a date is being picked must not start it again.
        if (picker is null != _state?.DatePicker is null) DatePickerChanged?.Invoke(_state?.DatePicker);
    }

    public Task TogglePassageAsync(PassageModel passage) => send(DayEvents.TogglePassageRead(passage.Index));

    public Task OpenPassageAsync(PassageModel passage) => send(DayEvents.OpenPassage(passage.Index));

    public Task ToggleDayAsync() => send(DayEvents.ToggleDayRead);

    public Task AskAiAsync() => send(DayEvents.AskAi);

    public Task EditDateAsync() => send(DayEvents.EditDate);

    public Task DismissDateAsync() => send(DayEvents.DismissDate);

    public Task SaveDateAsync(DateOnly date, TimeOnly time) => send(DayEvents.SaveDate(date, time));

    /// <param name="text">As the text box has it, which ends a line with a carriage return alone.</param>
    public Task ChangeNotesAsync(string text)
    {
        var notes = LineBreaks.Normalize(text);
        // Notes from another device may end their lines another way, which showing them is no change of.
        if (notes == LineBreaks.Normalize(_echoedNotes.Text) || !_echoedNotes.Change(notes)) return Task.CompletedTask;
        Notes = notes;
        return send(DayEvents.ChangeNotes(notes));
    }

    /// <summary>Whether a text box with this text already shows the notes.</summary>
    public bool IsNotesText(string text) => LineBreaks.Normalize(text) == LineBreaks.Normalize(Notes);

    public Task FocusNotesAsync() => send(DayEvents.FocusNotes);

    public Task ClearNotesAsync() => send(DayEvents.ClearNotes);

    public Task GoBackAsync() => send(DayEvents.Back);

    /// <summary>What a notice says, null when this version has no text for it.</summary>
    public AppNotice? NoticeOf(DayAction action) => action switch
    {
        // It comes written, with nothing to say what it is about.
        { Type: "text", Text: { } text } => AppNotice.Information(text),
        { Key: "FAILED_TO_TOGGLE_CHAPTER" } when _texts is { } texts =>
            AppNotice.Error(texts.Strings.Get("day_failed_to_toggle_chapter")),
        { Key: "NOTHING_TO_DELETE" } when _texts is { } texts =>
            AppNotice.Information(texts.Strings.Get("day_nothing_to_delete")),
        _ => null,
    };

    private void Draw()
    {
        if (_state is { } day && _texts is { } texts)
        {
            var (strings, culture) = (texts.Strings, texts.Strings.Culture);
            Title = strings.Get("day_day_title", day.DayIndex);
            Week = strings.Get("day_week_title", day.WeekNumber);
            Progress = $"{day.CompletedPassagesCount}/{day.TotalPassagesCount} {strings.Get("day_passages_completed")}";
            IsRead = day.IsRead;
            ToggleText = strings.Get(day.IsRead ? "day_mark_as_unread" : "day_mark_as_read");
            PlannedDate = day.PlannedReadDate?.ToString("D", culture) ?? "";
            CompletedDate = day switch
            {
                { IsRead: false } => "",
                { ReadDate: { } readDate } => readDate.ToString("f", culture),
                _ => strings.Get("day_no_date_set"),
            };
            Notes = _echoedNotes.Text;
            Passages.Match(
                [.. Enumerable.Range(0, day.Passages.Count)],
                passage => passage.Index,
                index => new PassageModel(index));
            for (var i = 0; i < day.Passages.Count; i++) Passages[i].Update(day.Passages[i], texts);
        }
        IsLoaded = _state is not null && _texts is not null;
    }
}
