using BiblePlanner.Client.App;
using BiblePlanner.Client.Localization;
using BiblePlanner.Client.ReadingPlan;
using Xunit;

namespace BiblePlanner.Client.Tests;

public sealed class ReadingPlanModelTests
{
    private readonly List<object> _sent = [];
    private readonly List<int> _scrolls = [];
    private readonly ReadingPlanModel _model;
    private int _flashes;

    public ReadingPlanModelTests()
    {
        _model = new ReadingPlanModel(screenEvent =>
        {
            _sent.Add(screenEvent);
            return Task.CompletedTask;
        });
        _model.ScrollRequested += _scrolls.Add;
        _model.FlashStarted += () => _flashes++;
        _model.UpdateTexts(Texts("en"));
    }

    [Fact]
    public void Shows_nothing_while_the_plan_loads()
    {
        _model.Update(new ReadingPlanState(ReadingPlanType.BOOKS, null, 0, false));

        Assert.False(_model.IsLoaded);
        Assert.Equal(ReadingPlanType.BOOKS, _model.Plan);
        Assert.Empty(_model.Sections);
    }

    [Fact]
    public void Draws_the_weeks_and_their_days()
    {
        _model.Update(State());

        Assert.True(_model.IsLoaded);
        Assert.Equal(["THIS WEEK", "UP NEXT"], _model.Sections.Select(section => section.Title));
        Assert.Equal(["", "See 3 more weeks"], _model.Sections.Select(section => section.MoreText));
        var week = _model.Sections[0].Weeks[0];
        Assert.Equal(("Week 1", "1 of 2 days", 50.0, true), (week.Title, week.Summary, week.Progress, week.IsExpanded));
        Assert.Equal(
            [("Day 1", "Genesis 1-3", "25", "Dec", ""), ("Day 2", "Genesis 4-7", "26", "Dec", "Today")],
            week.Days.Select(day => (day.Title, day.Reading, day.DayOfMonth, day.Month, day.Badge)));
        Assert.Equal("Day 1 read, Genesis 1-3", week.Days[0].CheckName);
        Assert.Equal([false, true], week.Days.Select(day => day.IsNext));
    }

    [Fact]
    public void Keeps_the_same_rows_when_a_day_is_marked()
    {
        _model.Update(State());
        var week = _model.Sections[0].Weeks[0];
        var day = week.Days[1];

        _model.Update(State(isSecondDayRead: true));

        Assert.Same(week, _model.Sections[0].Weeks[0]);
        Assert.Same(day, week.Days[1]);
        Assert.True(day.IsRead);
        Assert.Equal("", day.Badge);
    }

    [Fact]
    public void Speaks_the_language_it_is_given()
    {
        _model.Update(State());

        _model.UpdateTexts(Texts("pt-BR"));

        Assert.Equal("ESTA SEMANA", _model.Sections[0].Title);
        Assert.Equal("1,5%", _model.Progress!.Percent);
        Assert.Equal("1 dia seguido", _model.Progress.Streak);
    }

    [Fact]
    public void Skips_the_first_scroll_and_follows_the_next()
    {
        _model.Update(State() with { ScrollToWeekNumber = 2, ScrollToWeekIsAutomatic = true });
        _model.Update(State() with { ScrollToWeekNumber = 5, ScrollToWeekIsAutomatic = false });

        Assert.Equal([5], _scrolls);
        Assert.Equal([ReadingPlanEvents.ScrollToWeekCompleted, ReadingPlanEvents.ScrollToWeekCompleted], _sent);
    }

    [Fact]
    public void Flashes_a_day_once_until_it_ends()
    {
        var flashing = State(flashTarget: 2);
        _model.Update(flashing);
        _model.Update(flashing);

        Assert.Equal(1, _flashes);
        Assert.Equal([false, true], _model.Sections[0].Weeks[0].Days.Select(day => day.IsFlashing));

        _model.Update(State());
        Assert.False(_model.Sections[0].Weeks[0].Days[1].IsFlashing);
    }

    [Fact]
    public async Task Selecting_the_plan_it_shows_sends_nothing()
    {
        _model.Update(State());

        await _model.SelectPlanAsync(ReadingPlanType.CHRONOLOGICAL);
        Assert.Empty(_sent);

        await _model.SelectPlanAsync(ReadingPlanType.BOOKS);
        Assert.Equal(ReadingPlanEvents.SelectPlan(ReadingPlanType.BOOKS), Assert.Single(_sent));
    }

    [Fact]
    public async Task Keeps_the_last_order_picked_when_an_earlier_one_answers()
    {
        _model.Update(State());

        await _model.SelectPlanAsync(ReadingPlanType.BOOKS);
        await _model.SelectPlanAsync(ReadingPlanType.CHRONOLOGICAL);
        await _model.SelectPlanAsync(ReadingPlanType.BOOKS);
        _model.Update(State());

        Assert.Equal(3, _sent.Count);
        Assert.Equal(ReadingPlanType.BOOKS, _model.Plan);
        _model.Update(State() with { Plan = ReadingPlanType.BOOKS });
        _model.Update(State());
        Assert.Equal(ReadingPlanType.CHRONOLOGICAL, _model.Plan);
    }

    [Fact]
    public async Task Tells_every_change_of_a_week_and_keeps_the_last()
    {
        _model.Update(State());
        var week = _model.Sections[0].Weeks[0];

        await _model.ExpandWeekAsync(week, isExpanded: true);
        Assert.Empty(_sent);
        await _model.ExpandWeekAsync(week, isExpanded: false);
        await _model.ExpandWeekAsync(week, isExpanded: true);
        await _model.ExpandWeekAsync(week, isExpanded: false);
        Assert.Equal(3, _sent.Count);

        _model.Update(State());
        _model.Reset();
        await _model.ExpandWeekAsync(week, isExpanded: true);
        Assert.Equal(3, _sent.Count);
    }

    [Fact]
    public void Scrolls_once_for_a_request_that_stays_in_the_state()
    {
        var scrolling = State() with { ScrollToWeekNumber = 5, ScrollToWeekIsAutomatic = false };
        _model.Update(scrolling);
        _model.Update(scrolling);
        Assert.Equal([5], _scrolls);
        Assert.Single(_sent);

        _model.Update(State());
        _model.Update(scrolling);
        Assert.Equal([5, 5], _scrolls);
    }

    [Fact]
    public async Task Marks_the_day_of_the_hero_and_of_a_row()
    {
        _model.Update(State());

        await _model.MarkHeroReadAsync();
        await _model.ToggleDayReadAsync(_model.Sections[0].Weeks[0].Days[0]);

        Assert.Equal([ReadingPlanEvents.ToggleDayRead(1, 2), ReadingPlanEvents.ToggleDayRead(1, 1)], _sent);
    }

    [Fact]
    public async Task Marks_the_day_of_the_hero_once_until_the_state_moves_on()
    {
        _model.Update(State());

        await _model.MarkHeroReadAsync();
        await _model.MarkHeroReadAsync();
        Assert.Equal([ReadingPlanEvents.ToggleDayRead(1, 2)], _sent);

        _model.Update(State());
        await _model.MarkHeroReadAsync();
        Assert.Equal([ReadingPlanEvents.ToggleDayRead(1, 2), ReadingPlanEvents.ToggleDayRead(1, 2)], _sent);
    }

    [Theory]
    [InlineData(PlanMode.New,"YOUR FIRST READING", "Dec 26", "Day 2 of 364", "Welcome! One chapter at a time — you can do this.")]
    [InlineData(PlanMode.OnTrack, "TODAY'S READING", "Dec 26", "Day 2 of 364", "")]
    [InlineData(PlanMode.CaughtUp, "YOU'RE UP TO DATE", "", "Tomorrow · Day 2", "All caught up! You have already read everything planned for today.")]
    [InlineData(PlanMode.Ahead, "YOU'RE AHEAD", "", "Next · Day 2", "You're 1 day ahead of plan. Keep your pace.")]
    [InlineData(PlanMode.Behind, "PICK UP WHERE YOU LEFT OFF", "", "Day 2 · Dec 26", "You're 3 days behind — no rush.")]
    public void Leads_to_the_reading_in_every_mode(PlanMode mode, string kicker, string date, string dayText, string note)
    {
        _model.Update(State(mode));

        var hero = _model.Hero!;
        Assert.Equal((kicker, "Genesis 4-7", date, dayText, note), (hero.Kicker, hero.Title, hero.Date, hero.DayText, hero.Note));
        Assert.Equal(
            mode == PlanMode.Behind ? "Skip to today · Day 5 (Revelation)" : "",
            hero.SkipToToday);
    }

    [Fact]
    public async Task Congratulates_when_the_plan_is_done()
    {
        _model.Update(State(PlanMode.Done));

        Assert.Equal("Plan complete!", _model.Hero!.Title);
        Assert.Equal("What an achievement. 364 days in the Word.", _model.Hero.DayText);
        await _model.MarkHeroReadAsync();
        Assert.Empty(_sent);
    }

    [Fact]
    public void Tells_how_long_without_reading_when_behind()
    {
        _model.Update(State(PlanMode.Behind));

        Assert.Equal("No reading for 4 days", _model.Progress!.Streak);
        Assert.Equal("363 days remaining", _model.Progress.DaysRemaining);
    }

    [Theory]
    [InlineData("milestone_book_completed", "GEN", "You finished Genesis. Next chapter!")]
    [InlineData("overall_halfway", null, "Halfway there!")]
    [InlineData("a_key_kotlin_adds_later", null, "Every journey starts with one page.")]
    public void Motivates(string key, string? bookId, string expected)
    {
        Assert.Equal(expected, Texts("en").Motivation(new MotivationState(key, bookId)));
    }

    [Theory]
    [InlineData("en", "Jan 5", "12.35%")]
    [InlineData("pt-BR", "5 de jan.", "12,35%")]
    [InlineData("es", "5 ene", "12,35\u00A0%")]
    public void Writes_dates_and_percentages_as_the_language_does(string locale, string date, string percent)
    {
        var texts = Texts(locale);

        Assert.Equal(date, texts.ShortDate(new DateOnly(2027, 1, 5)));
        Assert.Equal(percent, texts.Percent(12.345678));
    }

    [Theory]
    [InlineData("en", 0, "0 days in a row")]
    [InlineData("en", 1, "1 day in a row")]
    [InlineData("pt-BR", 0, "0 dia seguido")]
    [InlineData("es", 2, "2 días seguidos")]
    public void Picks_the_plural_of_the_language(string locale, int count, string expected)
    {
        Assert.Equal(expected, new AppStrings(locale).GetPlural("reading_plan_streak_days_label", count));
    }

    private static AppTexts Texts(string locale) => new(
        new AppStrings(locale),
        new Dictionary<string, string> { ["GEN"] = "Genesis", ["REV"] = "Revelation" },
        new Dictionary<string, string>(),
        new Dictionary<string, string>(),
        "support@example.com");

    private static ReadingPlanState State(
        PlanMode mode = PlanMode.OnTrack,
        bool isSecondDayRead = false,
        int flashTarget = 0) => new(
        ReadingPlanType.CHRONOLOGICAL,
        new LoadedPlanState(
            Progress: 1.5,
            ReadDaysCount: 1,
            TotalDaysCount: 364,
            Motivation: new MotivationState("streak_1", null),
            Status: new PlanStatusState(
                mode,
                NextDay: new PlanDayRefState(1, 2, 2, [new PassageState("GEN", "4-7")], new DateOnly(2026, 12, 26)),
                TodayDay: new PlanDayRefState(1, 5, 5, [new PassageState("REV", null)], new DateOnly(2026, 12, 29)),
                TotalDays: 364,
                ShownStreakDays: 1,
                DaysAhead: 1,
                DaysBehind: 3,
                DaysSinceLastRead: 4),
            Sections:
            [
                new WeekSectionState(
                    WeekGroup.Current,
                    [
                        new WeekState(1, 1, 2, true,
                        [
                            Day(1, isRead: true, isToday: false, "1-3"),
                            Day(2, isSecondDayRead, isToday: true, "4-7"),
                        ]),
                    ],
                    TotalWeeks: null,
                    IsExpanded: true),
                new WeekSectionState(
                    WeekGroup.Upcoming,
                    [new WeekState(2, 0, 7, false, []), new WeekState(3, 0, 7, false, [])],
                    TotalWeeks: 5,
                    IsExpanded: false),
            ],
            FlashTargetGlobalIndex: flashTarget),
        ScrollToWeekNumber: 0,
        ScrollToWeekIsAutomatic: false);

    private static DayState Day(int number, bool isRead, bool isToday, string chapters) => new(
        number,
        GlobalIndex: number,
        isRead,
        isToday,
        IsOverdue: false,
        IsActive: isToday,
        IsAccented: isToday,
        ShouldShowYear: false,
        PlannedReadDate: new DateOnly(2026, 12, 24 + number),
        [new PassageState("GEN", chapters)]);
}
