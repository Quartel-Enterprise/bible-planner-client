using System.Globalization;
using System.Xml.Linq;
using BiblePlanner.Client.ReadingPlan;
using BiblePlanner.Client.Reminders;
using Xunit;

namespace BiblePlanner.Client.Tests;

public sealed class ReminderTests
{
    private static readonly DateOnly Today = new(2026, 12, 26);

    private static readonly RemindersState State = new(new TimeOnly(8, 30), [Planned(0), Planned(1)], Snoozed: null, UnreadDates: null);

    private const string Key = "0123456789abcdef";

    [Fact]
    public void Plans_each_day_at_its_hour()
    {
        var planned = ReminderNotification.From(State, Recorder.Texts(), Key, AtLocal(Today, new TimeOnly(8, 0)));

        Assert.Equal(["2026-12-26", "2026-12-27"], planned.Select(reminder => reminder.Tag));
        Assert.Equal(AtLocal(Today, State.Time), planned[0].At);
        Assert.Equal(AtLocal(Today.AddDays(1), State.Time), planned[1].At);
    }

    [Fact]
    public void Leaves_out_an_hour_that_went_by()
    {
        var planned = ReminderNotification.From(State, Recorder.Texts(), Key, AtLocal(Today, State.Time));

        Assert.Equal("2026-12-27", Assert.Single(planned).Tag);
    }

    [Theory]
    [InlineData("en", "Today’s reading", "Genesis 7-9 · Day 3 of 364")]
    [InlineData("pt-BR", "Leitura de hoje", "Genesis 7-9 · Dia 3 de 364")]
    public void Says_what_to_read_and_opens_it(string locale, string title, string text)
    {
        var content = ReminderNotification.From(State, Recorder.Texts(locale), Key, DateTimeOffset.MinValue)[0].Content;

        var toast = XElement.Parse(content);
        Assert.Equal([title, text], toast.Descendants("text").Select(line => line.Value));
        Assert.Equal("protocol", toast.Attribute("activationType")!.Value);
        Assert.Equal(new ReminderLink(ReadingPlanType.BOOKS, 1, 3), ReminderLink.From(new Uri(toast.Attribute("launch")!.Value), Key));
    }

    [Theory]
    [InlineData(ReminderMessageKind.TODAY, null, "Today’s reading")]
    [InlineData(ReminderMessageKind.KEEP_STREAK, 12, "Keep your 12-day streak going")]
    [InlineData(ReminderMessageKind.CATCH_UP, null, "Today’s reading, at your own pace")]
    [InlineData(ReminderMessageKind.COME_BACK, null, "How about picking up your reading today?")]
    public void Says_what_fits_the_person_that_day(ReminderMessageKind message, int? streakDays, string title)
    {
        var state = State with { Planned = [Planned(0, message, streakDays)] };

        var content = ReminderNotification.From(state, Recorder.Texts(), Key, DateTimeOffset.MinValue)[0].Content;

        Assert.Equal(title, XElement.Parse(content).Descendants("text").First().Value);
    }

    [Theory]
    [InlineData("bibleplanner://reminder/BOOKS/1/3")]
    [InlineData("https://reminder/BOOKS/1/3")]
    [InlineData("bibleplanner-windows://login/BOOKS/1/3")]
    [InlineData("bibleplanner-windows://reminder/BOOKS/1")]
    [InlineData("bibleplanner-windows://reminder/BOOKS/1/3/4")]
    [InlineData("bibleplanner-windows://reminder/BOOKS/1/3/MarkRead")]
    [InlineData("bibleplanner-windows://reminder/BOOKS/1/3/MarkRead/fedcba9876543210")]
    [InlineData("bibleplanner-windows://reminder/BOOKS/1/3/Snooze/0123")]
    [InlineData("bibleplanner-windows://reminder/BOOKS/1/3/Open/0123456789abcdef")]
    [InlineData("bibleplanner-windows://reminder/BOOKS/1/3/1/0123456789abcdef")]
    [InlineData("bibleplanner-windows://reminder/OTHER/1/3/MarkRead/0123456789abcdef")]
    [InlineData("bibleplanner-windows://reminder/OTHER/1/3")]
    [InlineData("bibleplanner-windows://reminder/1/1/3")]
    [InlineData("bibleplanner-windows://reminder/BOOKS/-1/3")]
    [InlineData("bibleplanner-windows://reminder/BOOKS/1/99999999999")]
    public void Opens_nothing_from_another_address(string address) => Assert.Null(ReminderLink.From(new Uri(address), Key));

    [Fact]
    public void Opens_nothing_without_an_address() => Assert.Null(ReminderLink.From(null, Key));

    [Theory]
    [InlineData("en", "Mark as read", "Read now", "Remind me later")]
    [InlineData("es", "Marcar como leído", "Leer ahora", "Más tarde")]
    public void Has_a_button_for_each_answer(string locale, string markRead, string readNow, string snooze)
    {
        var content = ReminderNotification.From(State, Recorder.Texts(locale), Key, DateTimeOffset.MinValue)[0].Content;

        var buttons = XElement.Parse(content).Descendants("action").ToList();
        Assert.Equal([markRead, readNow, snooze], buttons.Select(button => button.Attribute("content")!.Value));
        Assert.All(buttons, button => Assert.Equal("protocol", button.Attribute("activationType")!.Value));
        Assert.Equal(
            [
                new ReminderLink(ReadingPlanType.BOOKS, 1, 3, ReminderButton.MarkRead),
                new ReminderLink(ReadingPlanType.BOOKS, 1, 3),
                new ReminderLink(ReadingPlanType.BOOKS, 1, 3, ReminderButton.Snooze),
            ],
            buttons.Select(button => ReminderLink.From(new Uri(button.Attribute("arguments")!.Value), Key)));
    }

    [Fact]
    public void Has_only_the_button_that_works_without_a_key()
    {
        var content = ReminderNotification.From(State, Recorder.Texts(), "", DateTimeOffset.MinValue)[0].Content;

        Assert.Equal("Read now", Assert.Single(XElement.Parse(content).Descendants("action")).Attribute("content")!.Value);
    }

    [Fact]
    public void Answers_no_button_without_a_key()
    {
        var address = new ReminderLink(ReadingPlanType.BOOKS, 1, 3, ReminderButton.MarkRead).ToUri("");

        Assert.Null(ReminderLink.From(address, ""));
    }

    [Fact]
    public void Plans_the_one_put_off_at_its_own_hour_in_the_place_of_its_date()
    {
        var until = Today.ToDateTime(new TimeOnly(9, 41, 7));
        var state = State with { Planned = [Planned(1)], Snoozed = new SnoozedReminderState(until, Planned(0)) };

        var planned = ReminderNotification.From(state, Recorder.Texts(), Key, AtLocal(Today, State.Time));

        Assert.Equal(["2026-12-27", "2026-12-26"], planned.Select(reminder => reminder.Tag));
        Assert.Equal(AtLocal(Today, new TimeOnly(9, 41, 7)), planned[1].At);
        Assert.Single(ReminderNotification.From(state, Recorder.Texts(), Key, AtLocal(Today, new TimeOnly(10, 0))));
    }

    [Fact]
    public void Keeps_the_key_of_the_notifications_already_planned()
    {
        var folder = Directory.CreateTempSubdirectory();
        try
        {
            var made = ReminderKey.In(folder.FullName);

            Assert.Equal(32, made.Length);
            Assert.Equal(made, ReminderKey.In(folder.FullName));
            Assert.Equal("", ReminderKey.In(null));
        }
        finally
        {
            folder.Delete(recursive: true);
        }
    }

    [Fact]
    public void Writes_the_hour_the_same_in_any_language()
    {
        var before = CultureInfo.CurrentCulture;
        CultureInfo.CurrentCulture = new CultureInfo("en-US");
        try
        {
            Assert.Contains("21:05", ReminderEvents.SetTime(new TimeOnly(21, 5)).ToString(), StringComparison.Ordinal);
        }
        finally
        {
            CultureInfo.CurrentCulture = before;
        }
    }

    private static PlannedReminderState Planned(
        int daysAhead,
        ReminderMessageKind message = ReminderMessageKind.TODAY,
        int? streakDays = null) => new(
        Today.AddDays(daysAhead),
        ReadingPlanType.BOOKS,
        WeekNumber: 1,
        DayNumber: 3 + daysAhead,
        [new PassageState("GEN", "7-9")],
        DayIndex: 3 + daysAhead,
        DayCount: 364,
        Message: message,
        StreakDays: streakDays);

    private static DateTimeOffset AtLocal(DateOnly date, TimeOnly time) => new(date.ToDateTime(time, DateTimeKind.Local));
}
