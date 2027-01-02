using BiblePlanner.Client.App;
using BiblePlanner.Client.Completion;
using Xunit;

namespace BiblePlanner.Client.Tests;

public sealed class CompletionModelTests
{
    private static readonly CompletedDayState Today = new(
        DayTiming.ON_TIME,
        new DateOnly(2026, 12, 26),
        "Genesis 1-3",
        ChapterCount: 3,
        new CompletedStudyState(CompletedStudyKind.Free, 2, 3),
        ReminderOffer: null);

    private readonly Recorder _shared = new();
    private readonly CompletionModel _model;

    public CompletionModelTests()
    {
        _model = new CompletionModel(_shared.SendAsync);
        _model.UpdateTexts(Recorder.Texts());
    }

    [Fact]
    public void Says_that_today_was_read()
    {
        _model.Update(new CompletionState(null));
        Assert.False(_model.IsLoaded);

        _model.Update(new CompletionState(Today));

        Assert.Equal((true, "TODAY'S READING COMPLETE", "You finished Genesis 1-3"), (_model.IsLoaded, _model.Kicker, _model.Title));
        Assert.Contains("brings the 3 passages together", _model.Body, StringComparison.Ordinal);
        Assert.Equal("Daily study", _model.StudyTitle);
        Assert.Equal("Genesis 1-3 · summary, context and reflections for the 3 chapters", _model.StudySubtitle);
        Assert.Equal(("Generate today's study", "Today's reading complete · Genesis 1-3"), (_model.Button, _model.BannerTitle));
        Assert.Equal("2 of 3 free analyses left · generating uses 1", _model.Hint);
    }

    [Theory]
    [InlineData(DayTiming.OVERDUE, "You caught up on December 26", "a reading that was overdue")]
    [InlineData(DayTiming.EARLY, "You got ahead to December 26", "a reading you got ahead on")]
    public void Names_another_day(DayTiming timing, string title, string body)
    {
        _model.Update(new CompletionState(Today with { Timing = timing }));

        Assert.Equal(("READING FOR DECEMBER 26 COMPLETE", title), (_model.Kicker, _model.Title));
        Assert.Contains(body, _model.Body, StringComparison.Ordinal);
        Assert.Equal(("Study for December 26", "Reading for December 26 complete"), (_model.StudyTitle, _model.BannerTitle));
        Assert.Equal("Generate that day's study", _model.Button);
    }

    [Fact]
    public void Names_no_day_in_a_plan_without_dates()
    {
        _model.Update(new CompletionState(Today with { Timing = DayTiming.OVERDUE, PlannedReadDate = null }));

        Assert.Equal("You finished Genesis 1-3", _model.Title);
    }

    [Fact]
    public async Task Offers_only_a_study_it_can_open()
    {
        _model.Update(new CompletionState(Today with { Study = null }));
        await _model.OpenStudyAsync();
        Assert.Equal(("", ""), (_model.Button, _model.Hint));
        Assert.Empty(_shared.Sent);

        _model.Update(new CompletionState(Today with { Study = new CompletedStudyState(CompletedStudyKind.Exhausted, null, 3) }));
        Assert.Equal(("Subscribe to Pro", "Your 3 free analyses are used up"), (_model.Button, _model.Hint));

        _model.Update(new CompletionState(Today with { Study = new CompletedStudyState(CompletedStudyKind.Pro, null, null) }));
        await _model.OpenStudyAsync();
        await _model.NeverShowAgainAsync();
        await _model.CloseAsync();
        Assert.Equal(("View today's study", ""), (_model.Button, _model.Hint));
        Assert.Equal(
            ["""{"type":"openStudy"}""", """{"type":"neverShowAgain"}""", """{"type":"close"}"""],
            _shared.Sent);
    }

    [Theory]
    [InlineData("en", "only if the day\u2019s reading isn\u2019t marked yet")]
    [InlineData("pt-BR", "07:00")]
    public async Task Offers_the_reminder_at_its_hour(string locale, string text)
    {
        _model.UpdateTexts(Recorder.Texts(locale));
        _model.Update(new CompletionState(Today));
        Assert.Equal((false, "", ""), (_model.IsReminderOffered, _model.ReminderTitle, _model.ReminderText));

        _model.Update(new CompletionState(Today with { ReminderOffer = new ReminderOfferState(ReminderOfferKind.Offered, new TimeOnly(7, 0)) }));
        await _model.AcceptReminderAsync();
        await _model.DeclineReminderAsync();

        Assert.True(_model.IsReminderOffered);
        Assert.NotEqual("", _model.ReminderTitle);
        Assert.Contains(text, _model.ReminderText, StringComparison.Ordinal);
        Assert.Contains("7:00", _model.ReminderText, StringComparison.Ordinal);
        Assert.Equal(["""{"type":"acceptReminder"}""", """{"type":"declineReminder"}"""], _shared.Sent);
    }

    [Fact]
    public void Says_what_came_of_the_reminder_with_nothing_left_to_answer()
    {
        _model.Update(new CompletionState(Today with { ReminderOffer = new ReminderOfferState(ReminderOfferKind.TurnedOn, new TimeOnly(19, 30)) }));
        Assert.False(_model.IsReminderOffered);
        Assert.StartsWith("Reminder on, every day at 7:30", _model.ReminderTitle, StringComparison.Ordinal);

        _model.Update(new CompletionState(Today with { ReminderOffer = new ReminderOfferState(ReminderOfferKind.NotAllowed, null) }));
        Assert.Equal((false, "The reminder wasn\u2019t turned on"), (_model.IsReminderOffered, _model.ReminderTitle));

        _model.Update(new CompletionState(Today));
        Assert.Equal(("", ""), (_model.ReminderTitle, _model.ReminderText));
    }

    [Fact]
    public void Shows_as_an_error_only_what_went_wrong()
    {
        var strings = Recorder.Texts().Strings;

        Assert.Equal(NoticeKind.Error, new CompletionAction("notify", CompletionMessage.OFFLINE).ToNotice(strings)?.Kind);
        Assert.Equal(NoticeKind.Success, new CompletionAction("notify", CompletionMessage.NEVER_SHOW_CONFIRMATION).ToNotice(strings)?.Kind);
        Assert.Null(new CompletionAction(CompletionAction.Dismiss).ToNotice(strings));
    }
}
