using BiblePlanner.Client.App;
using BiblePlanner.Client.Help;
using BiblePlanner.Client.Studies;
using Xunit;

namespace BiblePlanner.Client.Tests;

public sealed class StudyModelTests
{
    private static readonly StudyOfferState Free = new(StudyOfferKind.Generate, IsPro: false, RemainingFree: 2, FreeLimit: 3);
    private static readonly StudyOfferState Existing = new(StudyOfferKind.View, IsPro: false, RemainingFree: null, FreeLimit: 3);
    private static readonly StudyOfferState Locked = new(StudyOfferKind.Locked, IsPro: false, RemainingFree: null, FreeLimit: 3);

    private static readonly DayStudyContentState DayContent = new("An overview", [], [], "A context", [], []);

    private static readonly DayStudyState Day = new("Genesis 1-3", Free, null, null, null, IsOpening: false);

    private static readonly ChapterStudyState Chapter = new("GEN", 3, null, false, null, null, null);

    private readonly Recorder _shared = new();
    private readonly DayStudyCardModel _card;
    private readonly DayStudyPageModel _day;
    private readonly ChapterStudyPageModel _chapter;

    public StudyModelTests()
    {
        _card = new DayStudyCardModel(_shared.SendAsync);
        _day = new DayStudyPageModel(_shared.SendAsync);
        _chapter = new ChapterStudyPageModel(_shared.SendAsync);
        _card.UpdateTexts(Recorder.Texts());
        _day.UpdateTexts(Recorder.Texts());
        _chapter.UpdateTexts(Recorder.Texts());
    }

    [Fact]
    public async Task Offers_the_study_of_the_day()
    {
        _ = _card.UpdateAsync(new DayStudyCardState(null, null, false));
        Assert.Equal(("Daily study", "Overview of this day's passages"), (_card.Study.Title, _card.Study.Subtitle));
        Assert.Equal((true, "", ""), (_card.IsShown, _card.Study.Badge, _card.Button));

        _ = _card.UpdateAsync(new DayStudyCardState(Free, null, false));
        await _card.OpenAsync();

        Assert.Equal(("Daily study", "2 free", "Generate"), (_card.Study.Title, _card.Study.Badge, _card.Button));
        Assert.Equal("Generating uses 1 free analysis", _card.Study.Subtitle);
        Assert.Equal(["""{"type":"open"}"""], _shared.Sent);
    }

    [Fact]
    public void Has_no_button_on_the_card_of_a_generation_whose_offer_is_not_known()
    {
        _ = _card.UpdateAsync(new DayStudyCardState(null, 1, false));

        Assert.Equal(("Generating your study…", true, ""), (_card.Study.Title, _card.Study.IsGenerating, _card.Button));
    }

    [Theory]
    [InlineData("en")]
    [InlineData("pt-BR")]
    [InlineData("es")]
    public void Keeps_room_for_all_the_card_may_say(string language)
    {
        _card.UpdateTexts(Recorder.Texts(language));

        foreach (var offer in new[] { Free, Existing, Locked, Free with { IsPro = true } })
        {
            _ = _card.UpdateAsync(new DayStudyCardState(offer, null, false));

            Assert.True(_card.LongestSubtitle.Length >= _card.Study.Subtitle.Length, _card.Study.Subtitle);
            Assert.True(_card.LongestButton.Length >= _card.Button.Length, _card.Button);
        }
        for (var phase = 0; phase < 4; phase++)
        {
            _ = _card.UpdateAsync(new DayStudyCardState(Free, phase, false));

            Assert.True(_card.LongestSubtitle.Length >= _card.Study.Subtitle.Length, _card.Study.Subtitle);
        }
    }

    [Fact]
    public void Leaves_the_day_without_a_card_that_does_not_open()
    {
        Assert.True(_card.IsShown);

        _card.Fail();

        Assert.False(_card.IsShown);
    }

    [Fact]
    public void Says_which_studies_exist_or_ran_out()
    {
        _ = _card.UpdateAsync(new DayStudyCardState(Existing, null, false));
        Assert.Equal(("Generated", "View", false), (_card.Study.Badge, _card.Button, _card.Study.IsLocked));

        _ = _card.UpdateAsync(new DayStudyCardState(Locked, null, false));
        Assert.Equal(("PRO", "Subscribe", true), (_card.Study.Badge, _card.Button, _card.Study.IsLocked));
        Assert.Equal("You have used your 3 free analyses", _card.Study.Subtitle);

        _ = _card.UpdateAsync(new DayStudyCardState(Free with { IsPro = true, RemainingFree = null }, null, false));
        Assert.Equal(("PRO", "Generate"), (_card.Study.Badge, _card.Button));
        Assert.Equal("Generate an overview of this day's passages", _card.Study.Subtitle);

        _ = _card.UpdateAsync(new DayStudyCardState(new StudyOfferState(StudyOfferKind.Unknown, true, null, null), null, false));
        Assert.Equal(("", "Generate"), (_card.Study.Badge, _card.Button));
    }

    [Fact]
    public async Task Follows_the_generation_on_the_card()
    {
        _ = _card.UpdateAsync(new DayStudyCardState(Free, null, true));
        await _card.OpenAsync();
        Assert.Empty(_shared.Sent);

        _ = _card.UpdateAsync(new DayStudyCardState(Free, 1, true));
        await _card.OpenAsync();

        Assert.Equal(
            ("Generating your study…", "Summarizing each chapter", "View"),
            (_card.Study.Title, _card.Study.Subtitle, _card.Button));
        Assert.Equal(["""{"type":"open"}"""], _shared.Sent);
    }

    [Fact]
    public async Task Tells_once_that_the_person_saw_the_study_of_the_day_ready()
    {
        await _card.ShowInViewAsync(true);
        await _card.UpdateAsync(new DayStudyCardState(Free, 3, false));
        Assert.Empty(_shared.Sent);

        await _card.UpdateAsync(new DayStudyCardState(Existing, null, false));
        await _card.UpdateAsync(new DayStudyCardState(Existing, null, true));
        await _card.ShowInViewAsync(false);
        await _card.ShowInViewAsync(true);

        Assert.Equal(["""{"type":"seen"}"""], _shared.Sent);
    }

    [Fact]
    public async Task Waits_for_the_day_to_be_in_view_to_tell_that_its_study_was_seen()
    {
        await _card.UpdateAsync(new DayStudyCardState(Existing, null, false));
        await _card.ShowInViewAsync(false);
        Assert.Empty(_shared.Sent);

        await _card.ShowInViewAsync(true);

        Assert.Equal(["""{"type":"seen"}"""], _shared.Sent);
    }

    [Fact]
    public async Task Tells_again_of_a_study_generated_once_more()
    {
        await _card.ShowInViewAsync(true);
        await _card.UpdateAsync(new DayStudyCardState(Existing, null, false));

        await _card.UpdateAsync(new DayStudyCardState(Existing, 0, false));
        await _card.UpdateAsync(new DayStudyCardState(Existing, null, false));

        Assert.Equal(["""{"type":"seen"}""", """{"type":"seen"}"""], _shared.Sent);
    }

    [Fact]
    public async Task Opens_a_study_that_exists_by_itself_once()
    {
        await _day.UpdateAsync(Day with { Offer = null });
        Assert.True(_day.IsLoading);

        await _day.UpdateAsync(Day with { Offer = Existing });
        Assert.True(_day.IsLoading);
        await _day.UpdateAsync(Day with { Offer = Existing, IsOpening = true });
        Assert.True(_day.IsLoading);
        await _day.UpdateAsync(Day with { Offer = Existing });

        Assert.Equal(["""{"type":"open"}"""], _shared.Sent);
        Assert.Equal((false, true, "View"), (_day.IsLoading, _day.Pending.IsOffered, _day.Pending.Button));
    }

    [Fact]
    public async Task Never_offers_a_study_about_to_open_by_itself()
    {
        var loading = new List<bool>();
        _day.PropertyChanged += (_, change) =>
        {
            if (change.PropertyName == nameof(_day.IsLoading)) loading.Add(_day.IsLoading);
        };

        await _day.UpdateAsync(Day with { Offer = Existing });

        Assert.Empty(loading);
        Assert.True(_day.IsLoading);
    }

    [Fact]
    public async Task Waits_for_a_click_to_generate_the_study_of_the_day()
    {
        await _day.UpdateAsync(Day);
        Assert.Empty(_shared.Sent);

        await _day.OpenAsync();
        await _day.UpdateAsync(Day with { IsOpening = true });
        await _day.OpenAsync();

        Assert.Equal(["""{"type":"open"}"""], _shared.Sent);
        Assert.Equal((false, "Genesis 1-3"), (_day.IsLoading, _day.Passages));
    }

    [Fact]
    public async Task Shows_the_steps_and_then_the_study_of_the_day()
    {
        await _day.UpdateAsync(Day with { Phase = 2 });

        Assert.Equal((true, false, null), (_day.Pending.IsGenerating, _day.Pending.IsOffered, _day.Study));
        Assert.Equal([true, true, false, false], _day.Pending.Phases.Select(phase => phase.IsDone));
        Assert.Equal([false, false, true, false], _day.Pending.Phases.Select(phase => phase.IsActive));

        await _day.UpdateAsync(Day with { Phase = 4, Study = DayContent });
        Assert.Null(_day.Study);
        await _day.UpdateAsync(Day with { Offer = Existing, Study = DayContent });

        Assert.Same(DayContent, _day.Study);
        Assert.Equal((false, false, false), (_day.IsLoading, _day.Pending.IsGenerating, _day.Pending.IsOffered));
        Assert.Empty(_shared.Sent);
    }

    [Fact]
    public async Task Keeps_the_study_on_screen_when_it_comes_again()
    {
        await _day.UpdateAsync(Day with { Study = DayContent });
        await _day.UpdateAsync(Day with { Study = DayContent with { Takeaways = [] } });

        Assert.Same(DayContent, _day.Study);
    }

    [Fact]
    public async Task Says_why_the_study_of_the_day_failed()
    {
        await _day.UpdateAsync(Day with { Error = StudyError.Generic });
        Assert.Equal("Could not load the study. Try again.", _day.Pending.Error);
        Assert.False(_day.Pending.IsOffered);

        await _day.RetryAsync();
        await _day.UpdateAsync(Day);

        Assert.Equal(("", true), (_day.Pending.Error, _day.Pending.IsOffered));
        Assert.Equal(["""{"type":"retry"}"""], _shared.Sent);
    }

    [Fact]
    public void Offers_and_generates_the_study_of_a_chapter()
    {
        _chapter.Update(Chapter);
        Assert.Equal((true, "Genesis 3"), (_chapter.IsLoading, _chapter.Chapter));

        _chapter.Update(Chapter with { Offer = Free });
        Assert.Equal((false, "Chapter study", "2 free"), (_chapter.IsLoading, _chapter.Pending.Title, _chapter.Pending.Badge));

        _chapter.Update(Chapter with { Phase = 0 });
        Assert.Equal("Reading Genesis 3", _chapter.Pending.Phases[0].Text);
        Assert.StartsWith("The AI is reading Genesis 3.", _chapter.Pending.Subtitle, StringComparison.Ordinal);

        _chapter.Update(Chapter with { Error = StudyError.Offline });
        Assert.StartsWith("The connection was lost", _chapter.Pending.Error, StringComparison.Ordinal);
    }

    [Fact]
    public void Shows_the_study_of_a_chapter()
    {
        _chapter.Update(Chapter with
        {
            Study = new ChapterStudyContentState(
                "A summary",
                "A context",
                [new OutlineSectionState(1, 7, "The fall"), new OutlineSectionState(8, 8, "The search")],
                ["Adam", "Eden"],
                new KeyVerseState(15, 15, "The promise", "A verse"),
                [new StudyReferenceState("EXO", 2, 1, 3)],
                ["A question"]),
        });

        var study = _chapter.Study!;
        Assert.Equal(["1-7, The fall", "8, The search"], study.Outline.Select(section => section.Name));
        Assert.Equal("Adam · Eden", study.People);
        Assert.Equal(
            ("KEY VERSE · 3:15", "A verse", "Genesis 3:15 · The promise"),
            (study.KeyVerseTitle, study.KeyVerse, study.KeyVerseCaption));
        Assert.Equal("Exodus 2:1-3", Assert.Single(study.References).Name);
        Assert.False(_chapter.IsLoading);
    }

    [Fact]
    public void Leaves_out_what_the_study_of_a_chapter_lacks()
    {
        _chapter.Update(Chapter with
        {
            Study = new ChapterStudyContentState("A summary", "A context", [], [], null, [], []),
        });

        Assert.Equal(("", "", "", ""), (
            _chapter.Study!.People,
            _chapter.Study.KeyVerseTitle,
            _chapter.Study.KeyVerse,
            _chapter.Study.KeyVerseCaption));
    }

    [Fact]
    public async Task Sends_what_was_clicked_in_the_study_of_a_chapter()
    {
        _chapter.Update(Chapter with { Offer = Free });
        await _chapter.GenerateAsync();
        _chapter.Update(Chapter with { Offer = Free, IsStarting = true });
        await _chapter.GenerateAsync();
        await _chapter.OpenSectionAsync(new StudyLinkModel(1, "", ""));
        await _chapter.OpenReferenceAsync(new StudyLinkModel(2, "", ""));
        await _chapter.ShareKeyVerseAsync();
        await _chapter.GoBackAsync();
        await _chapter.GoBackAsync();

        Assert.Equal(
            [
                """{"type":"generate"}""",
                """{"type":"openSection","index":1}""",
                """{"type":"openReference","index":2}""",
                """{"type":"shareKeyVerse"}""",
                """{"type":"back"}""",
            ],
            _shared.Sent);
    }

    [Theory]
    [InlineData("offline", 0, NoticeKind.Error, "You're offline right now, so the study can't be generated.")]
    [InlineData("limitReached", 0, NoticeKind.Information, "You've used all your free analyses.")]
    public void Says_what_happened(string type, int count, NoticeKind kind, string text) =>
        Assert.Equal(new AppNotice(kind, text), new StudyNotice(type, count).ToNotice(Recorder.Texts().Strings));

    [Fact]
    public void Says_nothing_of_what_it_does_not_know() =>
        Assert.Null(new StudyNotice("new").ToNotice(Recorder.Texts().Strings));

    [Fact]
    public void Has_every_text_in_every_language()
    {
        foreach (var locale in (string[])["en", "pt-BR", "es"])
        {
            var strings = Recorder.Texts(locale).Strings;
            foreach (var wording in (StudyWording[])[StudyWording.DayCard, StudyWording.Day, StudyWording.Chapter])
            {
                foreach (var phase in wording.Phases) Assert.NotEmpty(strings.Get(wording.Name(phase)));
                Assert.NotEmpty(strings.Get(wording.GeneratingTitle));
            }
            Assert.NotNull(new StudyNotice("wait", 2).ToNotice(strings));
        }
    }

    [Fact]
    public async Task Reports_a_study_only_once_there_is_one()
    {
        await _day.UpdateAsync(Day);
        _chapter.Update(Chapter);
        Assert.Null(_day.Report(DayStudyTab.Summary));
        Assert.Null(_chapter.Report());

        await _day.UpdateAsync(Day with { Study = DayContent });
        _chapter.Update(Chapter with { Study = new ChapterStudyContentState("A summary", "", [], [], null, [], []) });

        Assert.Equal("Daily study: Genesis 1-3 (Summary)\r\n\r\nAn overview", Reported(_day.Report(DayStudyTab.Summary)));
        Assert.Equal("AI study: Genesis 3\r\n\r\nA summary", Reported(_chapter.Report()));
    }

    [Theory]
    [InlineData(DayStudyTab.Summary, "(Summary)\r\n\r\nAn overview\n\nChapter 1: The start\n\nOne\nTwo")]
    [InlineData(DayStudyTab.Context, "(Context)\r\n\r\nA context\n\nAuthor: Moses")]
    [InlineData(DayStudyTab.Questions, "(Questions)\r\n\r\nWho?: Him\nWhy?: So")]
    public async Task Reports_the_part_of_a_day_that_is_open(DayStudyTab tab, string text)
    {
        await _day.UpdateAsync(Day with
        {
            Study = new DayStudyContentState(
                "An overview",
                [new("Chapter 1", "The start")],
                ["One", "Two"],
                "A context",
                [new("Author", "Moses")],
                [new("Who?", "Him"), new("Why?", "So")]),
        });

        var report = _day.Report(tab);

        Assert.Equal(AiContentSource.DayStudy, report?.Source);
        Assert.Equal($"Daily study: Genesis 1-3 {text}", Reported(report));
    }

    [Fact]
    public void Reports_every_part_of_a_chapter()
    {
        _chapter.Update(Chapter with
        {
            Study = new ChapterStudyContentState(
                "A summary",
                "A context",
                [new OutlineSectionState(1, 7, "The fall")],
                ["Adam", "Eden"],
                new KeyVerseState(15, 15, "The promise", "A verse"),
                [new StudyReferenceState("EXO", 2, 1, 3)],
                ["A question"]),
        });

        var report = _chapter.Report();
        var text = Reported(report);

        Assert.Equal(AiContentSource.ChapterStudy, report?.Source);
        Assert.All(
            ["A summary", "A context", "1-7: The fall", "Adam · Eden", "The promise", "Exodus 2:1-3", "A question"],
            part => Assert.Contains(part, text, StringComparison.Ordinal));
    }

    [Fact]
    public async Task Follows_the_studies_whose_page_was_left()
    {
        var studies = new BackgroundStudiesModel();
        studies.UpdateTexts(Recorder.Texts().Strings);
        studies.Connect(_shared.SendAsync);
        studies.Update(new BackgroundStudiesState([new("a", "Genesis 1-3", 1, false)]));
        var study = Assert.Single(studies.Studies);
        Assert.Equal(("Generating study — Genesis 1-3", "Summarizing each chapter"), (study.Title, study.Subtitle));

        studies.Update(new BackgroundStudiesState([new("a", "Genesis 1-3", 3, true)]));
        await studies.OpenAsync(study);
        await studies.DismissAsync(study);

        Assert.Same(study, Assert.Single(studies.Studies));
        Assert.Equal((true, "Study ready — Genesis 1-3", "Your analysis is ready."), (study.IsReady, study.Title, study.Subtitle));
        Assert.Equal(["""{"type":"open","key":"a"}""", """{"type":"dismiss","key":"a"}"""], _shared.Sent);

        studies.Connect(_shared.SendAsync);
        Assert.Empty(studies.Studies);
    }

    // What comes after the question to the person.
    private static string Reported(AiReport? report) => Uri.UnescapeDataString(report!.Url).Split("---\r\n", 2)[1];
}
