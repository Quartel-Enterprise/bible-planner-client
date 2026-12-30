using System.Text.Json;
using BiblePlanner.Client.App;
using BiblePlanner.Client.Bridge;
using BiblePlanner.Client.Days;
using BiblePlanner.Client.Localization;
using BiblePlanner.Client.ReadingPlan;
using Xunit;

namespace BiblePlanner.Client.Tests;

public sealed class DayPageModelTests
{
    private static readonly LoadedDayState Unread = new(
        DayIndex: 9,
        WeekNumber: 2,
        IsRead: false,
        PlannedReadDate: null,
        ReadDate: null,
        CompletedPassagesCount: 1,
        TotalPassagesCount: 2,
        Notes: "",
        Passages: [new("GEN", 3, 1, 17, true), new("OBA", null, null, null, false)],
        DatePicker: null);

    private readonly List<string> _sent = [];
    private readonly DayPageModel _model;

    public DayPageModelTests()
    {
        _model = new DayPageModel(screenEvent =>
        {
            _sent.Add(JsonSerializer.Serialize(screenEvent, BridgeJson.Options));
            return Task.CompletedTask;
        });
        _model.UpdateTexts(TextsIn("en"));
    }

    [Fact]
    public void Shows_nothing_until_the_day_loads()
    {
        _model.Update(new DayScreenState(null));
        Assert.False(_model.IsLoaded);

        Show(Unread);

        Assert.True(_model.IsLoaded);
    }

    [Fact]
    public void Describes_an_unread_day()
    {
        Show(Unread);

        Assert.Equal(("Day 9", "Week 2", "1/2 passages completed"), (_model.Title, _model.Week, _model.Progress));
        Assert.Equal(("Mark as read", "", ""), (_model.ToggleText, _model.PlannedDate, _model.CompletedDate));
        Assert.Equal(["Genesis 3, Verses 1–17", "OBA"], _model.Passages.Select(passage => passage.Name));
        Assert.Equal([true, false], _model.Passages.Select(passage => passage.IsRead));
    }

    [Fact]
    public void Writes_the_dates_of_a_read_day_in_the_apps_language()
    {
        _model.UpdateTexts(TextsIn("pt-BR"));

        Show(Unread with
        {
            IsRead = true,
            PlannedReadDate = new(2026, 12, 25),
            ReadDate = new DateTime(2026, 12, 26, 7, 5, 0),
        });

        Assert.Equal("sexta-feira, 25 de dezembro de 2026", _model.PlannedDate);
        Assert.Equal("sábado, 26 de dezembro de 2026 07:05", _model.CompletedDate);
        Assert.Equal("Marcar como não lido", _model.ToggleText);
    }

    [Fact]
    public void Says_a_read_day_has_no_date()
    {
        Show(Unread with { IsRead = true });

        Assert.Equal("No date set", _model.CompletedDate);
    }

    [Fact]
    public void Keeps_a_row_when_its_passage_is_marked()
    {
        Show(Unread);
        var row = _model.Passages[1];

        Show(Unread with { Passages = [Unread.Passages[0], Unread.Passages[1] with { IsRead = true }] });

        Assert.Same(row, _model.Passages[1]);
        Assert.True(row.IsRead);
    }

    [Fact]
    public async Task Never_replaces_what_was_typed_with_an_older_answer()
    {
        Show(Unread);
        await _model.ChangeNotesAsync("a");
        await _model.ChangeNotesAsync("ab");
        await _model.ChangeNotesAsync("abc");

        Show(Unread with { Notes = "ab" });
        Assert.Equal("abc", _model.Notes);
        Show(Unread with { Notes = "abc" });

        Assert.Equal("abc", _model.Notes);
        Assert.Equal(3, _sent.Count);
    }

    [Fact]
    public async Task Keeps_what_was_typed_when_a_state_from_before_it_arrives()
    {
        Show(Unread);
        await _model.ChangeNotesAsync("a");

        Show(Unread with { CompletedPassagesCount = 2 });

        Assert.Equal("a", _model.Notes);
    }

    [Fact]
    public async Task Keeps_what_was_typed_when_an_answer_comes_twice()
    {
        Show(Unread);
        await _model.ChangeNotesAsync("a");
        await _model.ChangeNotesAsync("ab");
        Show(Unread with { Notes = "a" });

        Show(Unread with { Notes = "a", CompletedPassagesCount = 2 });

        Assert.Equal("ab", _model.Notes);
    }

    [Fact]
    public async Task Shows_notes_deleted_elsewhere()
    {
        Show(Unread);
        await _model.ChangeNotesAsync("a");
        Show(Unread with { Notes = "a" });

        Show(Unread);

        Assert.Equal("", _model.Notes);
    }

    [Fact]
    public async Task Sends_line_breaks_as_the_other_apps_write_them()
    {
        Show(Unread);

        await _model.ChangeNotesAsync("one\rtwo");

        Assert.Equal(["""{"type":"changeNotes","notes":"one\ntwo"}"""], _sent);
        Assert.True(_model.IsNotesText("one\rtwo"));
    }

    [Fact]
    public async Task Showing_notes_is_not_a_change_of_them()
    {
        Show(Unread with { Notes = "one\r\ntwo" });

        await _model.ChangeNotesAsync("one\rtwo");

        Assert.Empty(_sent);
    }

    [Fact]
    public void Tells_only_when_the_date_editor_opens_and_closes()
    {
        var picker = new DatePickerState(new(2026, 12, 26), 7, 5, new(2026, 12, 27));
        var pickers = new List<DatePickerState?>();
        _model.DatePickerChanged += pickers.Add;
        Show(Unread);

        Show(Unread with { DatePicker = picker });
        Show(Unread with { DatePicker = picker with { InitialHour = 8 } });
        Show(Unread);

        Assert.Equal([picker, null], pickers);
    }

    [Fact]
    public void Has_the_text_of_each_message()
    {
        Assert.Equal(AppNotice.Information("There's nothing to delete yet"), _model.NoticeOf(new("message", Key: "NOTHING_TO_DELETE")));
        Assert.Equal(
            AppNotice.Error("Failed to toggle chapter read status"),
            _model.NoticeOf(new("message", Key: "FAILED_TO_TOGGLE_CHAPTER")));
        Assert.Equal(AppNotice.Information("As it came"), _model.NoticeOf(new("text", Text: "As it came")));
        Assert.Null(_model.NoticeOf(new("message", Key: "ADDED_LATER")));
    }

    private void Show(LoadedDayState day) => _model.Update(new DayScreenState(day));

    private static AppTexts TextsIn(string locale) =>
        new(
            new AppStrings(locale),
            new Dictionary<string, string> { ["GEN"] = "Genesis" },
            new Dictionary<string, string>(),
            new Dictionary<string, string>(),
            "support@example.com");
}
