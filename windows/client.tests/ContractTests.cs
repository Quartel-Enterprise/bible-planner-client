using System.Text.Json;
using BiblePlanner.Client.Account;
using BiblePlanner.Client.Annotations;
using BiblePlanner.Client.App;
using BiblePlanner.Client.Audio;
using BiblePlanner.Client.Books;
using BiblePlanner.Client.Episodes;
using BiblePlanner.Client.Bridge;
using BiblePlanner.Client.Chat;
using BiblePlanner.Client.Completion;
using BiblePlanner.Client.Covers;
using BiblePlanner.Client.Days;
using BiblePlanner.Client.Dialogs;
using BiblePlanner.Client.Donation;
using BiblePlanner.Client.Downloads;
using BiblePlanner.Client.EditProfile;
using BiblePlanner.Client.Help;
using BiblePlanner.Client.Legal;
using BiblePlanner.Client.Listening;
using BiblePlanner.Client.Navigation;
using BiblePlanner.Client.Paywall;
using BiblePlanner.Client.Preferences;
using BiblePlanner.Client.Profile;
using BiblePlanner.Client.Reader;
using BiblePlanner.Client.ReadingPlan;
using BiblePlanner.Client.ReleaseNotes;
using BiblePlanner.Client.Reminders;
using BiblePlanner.Client.Search;
using BiblePlanner.Client.SignIn;
using BiblePlanner.Client.Store;
using BiblePlanner.Client.Studies;
using BiblePlanner.Client.Subscription;
using BiblePlanner.Client.Verses;
using BiblePlanner.Client.Versions;
using BiblePlanner.Client.Connection;
using Xunit;

namespace BiblePlanner.Client.Tests;

public sealed class ContractTests
{
    [Fact]
    public void Reads_the_plan_the_bridge_writes()
    {
        var state = Read<ReadingPlanState>("reading-plan-state.json");

        Assert.Equal(ReadingPlanType.BOOKS, state.Plan);
        Assert.Equal(2, state.ScrollToWeekNumber);
        Assert.Equal(PlanMode.OnTrack, state.Loaded!.Status.Mode);
        Assert.Equal(new DateOnly(2026, 12, 26), state.Loaded.Status.NextDay!.PlannedReadDate);
        var day = Assert.Single(Assert.Single(Assert.Single(state.Loaded.Sections).Weeks).Days);
        Assert.True(day.IsRead);
        Assert.Equal(new PassageState("GEN", "1-3"), Assert.Single(day.Passages));
    }

    [Fact]
    public void Reads_the_app_state_the_bridge_writes()
    {
        var state = Read<AppState>("app-state.json");
        Assert.Equal(AppContrast.High, state.Contrast);

        Assert.Equal(AppTheme.DARK, state.Theme);
        Assert.Equal("pt-BR", state.Locale);
        Assert.Equal("GEN in PORTUGUESE_BRAZIL", state.BookNames["GEN"]);
        Assert.Equal("Pentateuch in PORTUGUESE_BRAZIL", state.BookGroupTitles["pentateuch"]);
        Assert.Equal("OldTestament in PORTUGUESE_BRAZIL", state.TestamentTitles["OldTestament"]);
        Assert.Equal("quare.software@gmail.com", state.SupportEmail);
    }

    [Fact]
    public void Writes_the_events_the_bridge_reads()
    {
        object[] events =
        [
            ReadingPlanEvents.SelectPlan(ReadingPlanType.BOOKS),
            ReadingPlanEvents.SelectPlan(ReadingPlanType.CHRONOLOGICAL),
            ReadingPlanEvents.ToggleWeek(3),
            ReadingPlanEvents.ToggleDayRead(weekNumber: 1, dayNumber: 2),
            ReadingPlanEvents.ToggleUpcoming,
            ReadingPlanEvents.ToggleCompleted,
            ReadingPlanEvents.SkipToToday,
            ReadingPlanEvents.ScrollToWeekCompleted,
            ReadingPlanEvents.FlashCompleted,
            ReadingPlanEvents.OpenDay(weekNumber: 1, dayNumber: 2),
            ReadingPlanEvents.OpenOptions,
            ReadingPlanEvents.DismissOptions,
            ReadingPlanEvents.EditStartDate,
            ReadingPlanEvents.DeleteProgress,
            ReadingPlanEvents.ResumeReading(weekNumber: 1, dayNumber: 2),
        ];

        AssertWrites("reading-plan-events.jsonl", events);
    }

    [Fact]
    public void Reads_the_day_the_bridge_writes()
    {
        var day = Read<DayScreenState>("day-state.json").Loaded!;

        Assert.Equal((9, 2, true), (day.DayIndex, day.WeekNumber, day.IsRead));
        Assert.Equal(new DateOnly(2026, 12, 25), day.PlannedReadDate);
        Assert.Equal(new DateTime(2026, 12, 26, 7, 5, 0), day.ReadDate);
        Assert.Equal("A note", day.Notes);
        Assert.Equal(
            [new PassageRowState("GEN", 3, 1, 17, true), new PassageRowState("OBA", null, null, null, false)],
            day.Passages);
        Assert.Equal(new DatePickerState(new(2026, 12, 26), 7, 5, new(2026, 12, 27)), day.DatePicker);
    }

    [Fact]
    public void Reads_the_actions_the_bridge_writes()
    {
        Assert.Equal(
            [
                new DayAction("message", Key: "NOTHING_TO_DELETE"),
                new DayAction("text", Text: "Something went wrong"),
                new DayAction("clearFocus"),
            ],
            ReadLines<DayAction>("day-actions.jsonl"));
        Assert.Equal(
            [new ReadingPlanAction(ReadingPlanAction.NoProgressToDelete)],
            ReadLines<ReadingPlanAction>("reading-plan-actions.jsonl"));
        Assert.Equal([new DialogAction(DialogAction.Error)], ReadLines<DialogAction>("delete-progress-actions.jsonl"));
    }

    [Fact]
    public void Reads_the_back_stack_the_bridge_writes()
    {
        Assert.Equal(
            [new RouteState(1, RouteKind.Main), new RouteState(2, RouteKind.Day), new RouteState(3, RouteKind.DeleteNotes)],
            Read<NavigationState>("navigation-state.json").Routes);
    }

    [Fact]
    public void Reads_the_dialogs_the_bridge_writes()
    {
        Assert.Equal(new StartDateState(new(2026, 12, 25)), Read<StartDateState>("start-date-state.json"));
        Assert.Equal(
            new DeleteProgressState(DeleteProgressStatus.Asking, IsSignedIn: true),
            Read<DeleteProgressState>("delete-progress-state.json"));
        Assert.Equal(new NotesLimitState(3, NotesLimitType.DAY), Read<NotesLimitState>("notes-limit-state.json"));
        Assert.Equal(new InAppUpdateState("2.18.0"), Read<InAppUpdateState>("in-app-update-state.json"));
    }

    [Fact]
    public void Writes_the_day_and_dialog_events_the_bridge_reads()
    {
        var date = new DateOnly(2026, 12, 26);
        AssertWrites(
            "day-events.jsonl",
            DayEvents.TogglePassageRead(1),
            DayEvents.ToggleDayRead,
            DayEvents.EditDate,
            DayEvents.DismissDate,
            DayEvents.SaveDate(date, new TimeOnly(7, 5)),
            DayEvents.ChangeNotes("A note"),
            DayEvents.FocusNotes,
            DayEvents.ClearNotes,
            DayEvents.Back,
            DayEvents.OpenPassage(1),
            DayEvents.AskAi);
        AssertWrites("start-date-events.jsonl", DialogEvents.SaveStartDate(date.AddDays(-1)), DialogEvents.Cancel);
        AssertWrites("confirmation-events.jsonl", DialogEvents.Confirm, DialogEvents.Cancel);
        AssertWrites(
            "navigation-events.jsonl",
            NavigationEvents.Close(2),
            NavigationEvents.ShowTab(MainTab.Books),
            NavigationEvents.ClickTab(MainTab.Profile),
            NavigationEvents.ReportAiContent(AiContentSource.DayStudy, AiReportStep.EmailOpened));
    }

    [Fact]
    public void Reads_the_books_the_bridge_writes()
    {
        var books = Read<BooksState>("books-state.json").Loaded!;

        Assert.Equal((TestamentFilter.All, "genese", "Genesis"), (books.Testament, books.SearchQuery, books.HighlightQuery));
        Assert.Equal(new SearchSuggestionState("JOB", "Job"), Assert.Single(books.SearchCorrection!.Suggestions));
        Assert.Equal(new ReferenceNoticeState("Genesis", 1, 99, 31), books.ReferenceNotice);
        Assert.Equal(
            new BookPassageState("Genesis 1:3", 1, 50, true, PassageTextStatus.Loaded, "Let there be light"),
            Assert.Single(books.Passages));
        var group = Assert.Single(books.Groups);
        Assert.Equal("pentateuch", group.Key);
        Assert.Equal(new BookState("GEN", "Genesis", "25 / 50", 0.5, "50%", false, true, new BookCoverState(0.5, false, false)), Assert.Single(group.Books));
        var filtered = Assert.Single(books.FilteredBooks);
        Assert.Equal(("OBA", null), (filtered.Id, filtered.Cover));
        Assert.True(books.AreCoverAnimationsEnabled);
        Assert.Equal([BookFilter.OnlyRead, BookFilter.Favorites], books.Filters);
        Assert.Equal((NameSortOrder.AlphabeticalDescending, BookLayout.GridMedium), (books.SortOrder, books.Layout));
        Assert.Equal([new BooksAction(BooksAction.ScrollToTop)], ReadLines<BooksAction>("books-actions.jsonl"));
    }

    [Fact]
    public void Reads_the_book_the_bridge_writes()
    {
        var book = Read<BookDetailsState>("book-details-state.json").Loaded!;

        Assert.Equal(("OBA", "minor_prophets", "A synopsis"), (book.BookId, book.GroupKey, book.Synopsis));
        Assert.Equal(new ChapterState(1, true), Assert.Single(book.Chapters));
        Assert.Equal((1, 100, 1), (book.Progress, book.ReadPercentage, book.ReadChaptersCount));
        Assert.Equal((true, true), (book.AreAllChaptersRead, book.IsFavorite));
        Assert.Equal((false, true), (book.IsSynopsisExpanded, book.IsConfirmingUnmarkAll));
        Assert.Equal((new BookCoverState(1, true, false), true), (book.Cover, book.AreCoverAnimationsEnabled));
        Assert.Equal(["1:10–14"], book.CoverPassages);
        Assert.True(book.IsFinalePlaying);
    }

    [Fact]
    public void Reads_the_finale_the_bridge_writes()
    {
        var finale = Read<BookFinaleState>("book-finale-state.json").Loaded!;

        Assert.Equal(("OBA", new BookCoverState(1, true, false), 0.5), (finale.BookId, finale.Cover, finale.InitialReadShare));
        Assert.Equal((true, true), (finale.IsFinalePlaying, finale.AreCoverAnimationsEnabled));
        Assert.Equal(["1:10–14"], finale.CoverPassages);
    }

    [Fact]
    public void Writes_the_books_events_the_bridge_reads()
    {
        AssertWrites(
            "books-events.jsonl",
            BooksEvents.Search("gen"),
            BooksEvents.SelectSuggestion("JOB"),
            BooksEvents.SelectTestament(TestamentFilter.NewTestament),
            BooksEvents.OpenFilters,
            BooksEvents.DismissFilters,
            BooksEvents.ToggleFilter(BookFilter.OnlyUnread),
            BooksEvents.OpenSort,
            BooksEvents.DismissSort,
            BooksEvents.SelectSortOrder(NameSortOrder.AlphabeticalAscending),
            BooksEvents.SelectLayout(BookLayout.List),
            BooksEvents.OpenBook("GEN"),
            BooksEvents.ToggleFavorite("GEN"),
            BooksEvents.OpenPassage("Genesis 1:3"),
            BooksEvents.SubmitSearch);
        AssertWrites(
            "book-details-events.jsonl",
            BookDetailsEvents.ToggleFavorite,
            BookDetailsEvents.ToggleSynopsis,
            BookDetailsEvents.ToggleAllChapters,
            BookDetailsEvents.ConfirmUnmarkAll,
            BookDetailsEvents.DismissUnmarkAll,
            BookDetailsEvents.Back,
            BookDetailsEvents.OpenChapter(3),
            BookDetailsEvents.OpenCoverPassage("1:10–14"),
            BookDetailsEvents.EndFinale,
            BookDetailsEvents.FailCover,
            BookDetailsEvents.ReplayFinale);
        AssertWrites(
            "book-finale-events.jsonl",
            BookFinaleEvents.EndFinale,
            BookFinaleEvents.FailCover,
            BookFinaleEvents.ReplayFinale,
            BookFinaleEvents.Continue,
            BookFinaleEvents.Close);
    }

    [Fact]
    public void Reads_the_reader_the_bridge_writes()
    {
        var reader = Read<ReaderState>("reader-state.json");

        Assert.Equal(("GEN", 2, true, "NVI"), (reader.BookId, reader.ChapterNumber, reader.IsChapterRead, reader.VersionAbbreviation));
        Assert.Equal((new ChapterLinkState("GEN", 1), new ChapterLinkState("GEN", 3)), (reader.Previous, reader.Next));
        var chapter = Assert.Single(reader.Chapters);
        Assert.Equal(("NVI", 2), (chapter.VersionId, chapter.FreeStudiesLeft));
        var yellow = new HighlightColorState("yellow", null, null, null);
        var custom = new HighlightColorState("c:200:60", 200, 80, 60);
        var (first, second) = (chapter.Verses[0], chapter.Verses[1]);
        Assert.Equal((4, "A heading", "A verse"), (first.Number, first.Heading, first.Text));
        Assert.Equal((true, yellow, NoteIcon.Text), (first.IsSelected, first.Highlight, first.NoteIcon));
        Assert.Equal((5, null, false), (second.Number, second.Heading, second.IsSelected));
        Assert.Equal(new HighlightRangeState(0, 7, custom), Assert.Single(second.HighlightRanges));
        Assert.Equal(new PhraseSpanState(8, 13), second.SelectedPhrase);
        Assert.Equal(new ReaderSettingsState(17.5, ReaderFont.LORA, true, true, new RulerState(4, true, false)), reader.Settings);
        Assert.Equal((false, true), (reader.IsLoadingPreviousChapter, reader.IsLoadingNextChapter));
        Assert.Equal([4, 5], reader.Focus!.VerseNumbers);
        var missing = Read<ReaderState>("reader-missing-state.json");
        Assert.Equal(ReaderContent.ChapterMissing, missing.Content);
        Assert.Equal(
            new MissingChapterState("A version", new DownloadState(DownloadStatus.Paused, 0.5, "50"), 4_300_000, IsStalled: true, new ChapterProblemState(ConnectionCause.Offline), CanReadDownloaded: true, IsResumedWhenFixed: true),
            missing.MissingChapter);
    }

    [Fact]
    public void Reads_the_appearance_the_bridge_writes()
    {
        var appearance = Read<AppearanceState>("reader-appearance-state.json");

        Assert.Equal((14, 24, 0.5), (appearance.MinFontSize, appearance.MaxFontSize, appearance.FontSizeStep));
        Assert.Equal(Enum.GetValues<ReaderFont>(), appearance.Fonts);
    }

    [Fact]
    public void Reads_the_versions_the_bridge_writes()
    {
        var state = Read<VersionsState>("bible-versions-state.json");

        Assert.Equal((VersionsStatus.Loaded, "nvj", true), (state.Status, state.SearchQuery, state.IsSyncOn));
        var group = Assert.Single(state.Groups);
        Assert.Equal("pt-BR", group.Language);
        Assert.Equal(
            [
                new VersionState("NVI", "A version", true, false, true, new(DownloadStatus.Downloaded, 0, ""), 4_300_000),
                new VersionState("NAA", "Another version", false, true, false, new(DownloadStatus.Downloading, 0.25, "25"), null),
            ],
            group.Versions);
        Assert.Equal([new VersionFilterState(null, true), new VersionFilterState("pt-BR", false)], state.Filters);
        Assert.Equal(new DeleteVersionState(true), Read<DeleteVersionState>("delete-version-state.json"));
        Assert.Equal(
            new PendingUpdateState("NVI", "A version", 4_300_000, true),
            Assert.Single(Read<PendingUpdatesState>("pending-bible-updates-state.json").Versions));
    }

    [Fact]
    public void Writes_the_reader_events_the_bridge_reads()
    {
        AssertWrites(
            "reader-events.jsonl",
            ReaderEvents.Back,
            ReaderEvents.Retry,
            ReaderEvents.ToggleRead("GEN", 2),
            ReaderEvents.MarkHeard("GEN", 2),
            ReaderEvents.OpenPrevious,
            ReaderEvents.OpenNext,
            ReaderEvents.OpenAppearance,
            ReaderEvents.OpenVersions,
            ReaderEvents.OpenAnnotations,
            ReaderEvents.Download,
            ReaderEvents.ReadDownloaded,
            ReaderEvents.ConnectionFixed,
            ReaderEvents.ShowChapter("GEN", 2),
            ReaderEvents.ReachStart,
            ReaderEvents.ReachEnd,
            ReaderEvents.FinishFocus,
            ReaderEvents.ClickVerse("GEN", 2, 4, VersePick.TOGGLE),
            ReaderEvents.ClickWord("GEN", 2, new WordPosition(4, 3), pick: null),
            ReaderEvents.HoldWord("GEN", 2, new WordPosition(4, 3)),
            ReaderEvents.DragPhrase("GEN", 2, new WordPosition(4, 3), new WordPosition(5, 7)),
            ReaderEvents.OpenNote("GEN", 2, 4),
            ReaderEvents.OpenStudy("GEN", 2, StudyEntry.CHAPTER_END),
            ReaderEvents.DismissCompletion,
            ReaderEvents.StepRuler(-1),
            ReaderEvents.DismissRuler);
        AssertWrites(
            "reader-appearance-events.jsonl",
            AppearanceEvents.ChangeFontSize(18.5),
            AppearanceEvents.CommitFontSize(18.5),
            AppearanceEvents.SelectFont(ReaderFont.NUNITO),
            AppearanceEvents.SetVerticalReading(true),
            AppearanceEvents.Dismiss,
            AppearanceEvents.SetNoteIcon(true),
            AppearanceEvents.SetRuler(true));
    }

    [Fact]
    public void Writes_the_versions_events_the_bridge_reads()
    {
        AssertWrites(
            "bible-versions-events.jsonl",
            VersionsEvents.Select("NVI"),
            VersionsEvents.Download("NVI"),
            VersionsEvents.Pause("NVI"),
            VersionsEvents.Resume("NVI"),
            VersionsEvents.Update("NVI"),
            VersionsEvents.Delete("NVI"),
            VersionsEvents.Search("nv"),
            VersionsEvents.SelectSuggestion("NAA"),
            VersionsEvents.OpenFilters,
            VersionsEvents.DismissFilters,
            VersionsEvents.ToggleFilter(null),
            VersionsEvents.ToggleFilter("pt-BR"),
            VersionsEvents.ClearFilters,
            PreferenceEvents.SetSync(true),
            VersionsEvents.Retry,
            VersionsEvents.Back);
        AssertWrites(
            "pending-bible-updates-events.jsonl",
            PendingUpdatesEvents.Toggle("NVI"),
            PendingUpdatesEvents.Update,
            PendingUpdatesEvents.Dismiss);
    }

    [Fact]
    public void Reads_the_selected_verses_the_bridge_writes()
    {
        var selection = Read<VerseSelectionState>("verse-selection-state.json");

        Assert.Equal(("GEN", 2, "4-5", 2), (selection.BookId, selection.ChapterNumber, selection.VerseNumbers, selection.VerseCount));
        Assert.Equal(new HighlightColorState("yellow", null, null, null), Assert.Single(selection.Presets));
        Assert.Equal(new HighlightColorState("c:200:60", 200, 80, 60), Assert.Single(selection.CustomColors));
        Assert.Equal(("yellow", true, true, "A phrase"), (selection.ActiveColorKey, selection.IsSaved, selection.HasNote, selection.PhraseQuote));
        Assert.Equal(["purple"], selection.LockedColorKeys);
        Assert.True(selection.CanCreateColors);
        Assert.Equal(new ColorPickerState(265, 80, 62, 30, 85, "#12", ColorCodeError.NOT_A_CODE, false), selection.Picker);
        Assert.Equal([new DeleteColorAction("deleted", true)], ReadLines<DeleteColorAction>("delete-color-actions.jsonl"));
        Assert.Equal([new VerseSelectionAction("copy", "A verse")], ReadLines<VerseSelectionAction>("verse-selection-actions.jsonl"));
        Assert.Equal(
            new VerseNoteState("GEN", 2, "4-5", "A verse", true, "A note", true, true, false),
            Read<VerseNoteState>("verse-note-state.json"));
        Assert.Equal(new ShareVerseState("Genesis 2:4", true), Read<ShareVerseState>("share-verse-state.json"));
        Assert.Equal([new ShareVerseAction("shareText", "A verse")], ReadLines<ShareVerseAction>("share-verse-actions.jsonl"));
    }

    [Fact]
    public void Writes_the_events_of_the_selected_verses_the_bridge_reads()
    {
        AssertWrites(
            "verse-selection-events.jsonl",
            VerseSelectionEvents.Close,
            VerseSelectionEvents.SelectWholeVerses,
            VerseSelectionEvents.Highlight("yellow"),
            VerseSelectionEvents.OpenLockedColor,
            VerseSelectionEvents.OpenPicker,
            VerseSelectionEvents.ChangeColor(new PickedColor(200, 70, 50)),
            VerseSelectionEvents.ChangeCode("#3A7BD5"),
            VerseSelectionEvents.ApplyColor,
            VerseSelectionEvents.CancelPicker,
            VerseSelectionEvents.RemoveColor("c:200:60"),
            VerseSelectionEvents.ToggleSaved,
            VerseSelectionEvents.OpenNote,
            VerseSelectionEvents.Share,
            VerseSelectionEvents.Copy);
        AssertWrites(
            "verse-note-events.jsonl",
            VerseNoteEvents.ChangeText("A note"),
            VerseNoteEvents.Save,
            VerseNoteEvents.Delete,
            VerseNoteEvents.ConfirmDelete,
            VerseNoteEvents.CancelDelete,
            VerseNoteEvents.Dismiss);
        AssertWrites("delete-color-events.jsonl", DeleteColorEvents.Delete(true), DeleteColorEvents.Cancel);
        AssertWrites("share-verse-events.jsonl", ShareVerseEvents.ShareText, ShareVerseEvents.ShareImage, ShareVerseEvents.Dismiss);
        AssertWrites(
            "share-image-events.jsonl",
            ShareImageEvents.SelectBackground("VIOLET"),
            ShareImageEvents.SelectFont(ShareCardFont.DM_SERIF),
            ShareImageEvents.ToggleStreak,
            ShareImageEvents.ToggleWatermark,
            ShareImageEvents.ToggleCustomColor,
            ShareImageEvents.ChangeCustomColor(200, 50),
            ShareImageEvents.OpenPhotos,
            ShareImageEvents.PickPhoto("C:/photo.jpg"),
            ShareImageEvents.FailPhoto,
            ShareImageEvents.Shared,
            ShareImageEvents.Saved,
            ShareImageEvents.Dismiss);
    }

    [Fact]
    public void Reads_the_image_of_the_verses_the_bridge_writes()
    {
        var image = Read<ShareImageState>("share-image-state.json");

        var colors = new CardColorsState(0xFF4D5C96, 0xFFA4699E, 0xFFFFFFFF, 0xB8FFFFFF);
        Assert.Equal(
            ("A verse", "Genesis 2:4", "NVI", "bible_planner_gen_2_4.png"),
            (image.Quote, image.Reference, image.VersionAbbreviation, image.FileName));
        Assert.Equal(colors, image.Colors);
        Assert.Equal([new CardBackgroundState("VIOLET", colors, true)], image.Backgrounds);
        Assert.Equal([ShareCardFont.LORA, ShareCardFont.DM_SERIF], image.Fonts);
        Assert.Equal((ShareCardFont.LORA, true, 7, true), (image.Font, image.HasStreak, image.StreakDays, image.HasWatermark));
        Assert.Equal(new CardCustomColorState(265, 50, 42, 20, 80, true, true), image.CustomColor);
        Assert.Equal(("C:/photo.jpg", true), (image.PhotoPath, image.IsPro));
        Assert.Equal(
            [new ShareImageAction(ShareImageAction.PickPhoto), new ShareImageAction(ShareImageAction.PhotoFailed)],
            ReadLines<ShareImageAction>("share-image-actions.jsonl"));
    }

    [Fact]
    public void Reads_the_annotations_the_bridge_writes()
    {
        var state = Read<AnnotationsState>("annotations-state.json");
        var content = state.Content!;

        Assert.Equal(("light", true, new PendingRemovalState("GEN", 1, "3")), (state.SearchQuery, state.IsRangePickerOpen, state.PendingRemoval));
        Assert.Equal((4, 1, true), (content.TotalCount, content.ShownCount, content.HasActiveFilters));
        Assert.Equal([new TypeFilterState(AnnotationTypeFilter.ALL, true)], content.Types);
        Assert.Equal([new ColorFilterState(new HighlightColorState("teal", null, null, null), 2, false)], content.Colors);
        Assert.Equal([new BookFilterState(null, 4, true), new BookFilterState("GEN", 3, false)], content.Books);
        Assert.Equal([new PeriodFilterState(AnnotationPeriod.LAST_7_DAYS, 1, true)], content.Periods);
        Assert.Equal(
            (new DateOnly(2026, 12, 1), new DateOnly(2026, 12, 5), new DateOnly(2026, 12, 26)),
            (content.RangeStart!.Value, content.RangeEnd!.Value, content.Today));
        Assert.Equal([new OtherVersionState("NAA", "NAA", 2)], content.OtherVersions);
        var group = Assert.Single(content.Groups);
        Assert.Equal((AnnotationGroupKind.Month, 9, 2025), (group.Kind, group.Month, group.Year));
        var item = Assert.Single(group.Items);
        Assert.Equal(("NVI-GEN-1-3", "3-4, 6", "A verse", true), (item.Key, item.VerseNumbers, item.Text, item.IsSaved));
        Assert.Equal(("A note", true), (item.Note, item.IsHandwritten));
        Assert.Equal(new HighlightColorState("c:200:60", 200, 80, 60), item.Color);
        Assert.Equal([new AnnotationPhraseState("A phrase", new HighlightColorState("yellow", null, null, null))], item.Phrases);
        Assert.Equal([new AnnotationsAction(AnnotationsAction.Removed)], ReadLines<AnnotationsAction>("annotations-actions.jsonl"));
    }

    [Fact]
    public void Reads_the_profile_the_bridge_writes()
    {
        var profile = Read<ProfileState>("profile-state.json");

        Assert.Equal(new AccountState(AccountStatus.LoggedIn, "Ana", "ana@example.com", "https://example.com/ana.png"), profile.Account);
        Assert.Equal((2, 1, 3), (profile.Annotations!.HighlightCount, profile.Annotations.SavedCount, profile.Annotations.NoteCount));
        Assert.Equal([new OtherVersionCountState("NAA", 4)], profile.Annotations.OtherVersions);
        Assert.Equal((AppTheme.DARK, "pt-BR", "A version", 0.5), (profile.Theme, profile.Locale, profile.BibleVersion, profile.DownloadProgress));
        Assert.Equal((new DateOnly(2026, 1, 5), new DateOnly(2026, 12, 26)), (profile.StartDate!.Value, profile.Today));
        Assert.Equal((true, true, "2.17.0"), (profile.CanBecomePro, profile.HasInstagram, profile.AppVersion));
        Assert.Equal((true, true, true), (profile.IsPro, profile.CanDonate, profile.IsCheckingForUpdate));
        Assert.Equal(
            [
                new ProfileAction("openLink", Url: "https://example.com"),
                new ProfileAction("notify", Notice: ProfileNotice.NoProgressToDelete),
            ],
            ReadLines<ProfileAction>("profile-actions.jsonl"));
    }

    [Fact]
    public void Reads_the_preferences_the_bridge_writes()
    {
        var theme = Read<ThemeState>("theme-state.json");
        Assert.Equal(AppContrast.Medium, theme.Contrast);
        var language = Read<LanguageState>("language-state.json");

        Assert.Equal((AppTheme.DARK, true), (theme.Theme, theme.IsSyncOn));
        Assert.False(theme.IsCoverAnimationsOn);
        Assert.Equal([AppTheme.LIGHT, AppTheme.DARK, AppTheme.SYSTEM], theme.Themes);
        Assert.Equal(("pt-BR", true), (language.Locale, language.IsSyncOn));
        Assert.Equal(["en", "pt-BR", "es"], language.Locales);
    }

    [Fact]
    public void Reads_the_sign_in_the_bridge_writes()
    {
        var login = Read<LoginState>("login-state.json");

        Assert.Equal([LoginProvider.GOOGLE, LoginProvider.APPLE], login.Providers);
        Assert.Equal((LoginProvider.GOOGLE, LoginError.CONNECTION), (login.LoadingProvider, login.Error));
        Assert.Equal([TestAccount.FREE, TestAccount.PRO], login.TestAccounts);
        Assert.Null(login.LoadingTestAccount);
        Assert.True(login.IsSigningIn);
        Assert.Equal([new LoginAction("openPage", "https://example.com")], ReadLines<LoginAction>("login-actions.jsonl"));
        Assert.Equal(new LoginWarningState("preferences_theme"), Read<LoginWarningState>("login-warning-state.json"));
        Assert.Equal(new LoginNudgeState(true), Read<LoginNudgeState>("login-nudge-state.json"));
        Assert.Equal(new LogoutState(LogoutStatus.Syncing), Read<LogoutState>("logout-state.json"));
        Assert.Equal(
            [new LogoutAction(LogoutAction.Error), new LogoutAction(LogoutAction.SignedOut)],
            ReadLines<LogoutAction>("logout-actions.jsonl"));
    }

    [Fact]
    public void Reads_the_account_the_bridge_writes()
    {
        var account = Read<AccountDetailsState>("account-details-state.json");

        Assert.Equal(("Ana", "ana@example.com", "https://example.com/ana.png", true), (account.Name, account.Email, account.PhotoUrl, account.IsDevicesExpanded));
        Assert.Equal(
            new AccountInfoState(LoginMethod.GOOGLE, new(RelativeTimeKind.Today, null, null), new TimeOnly(14, 5), new DateOnly(2026, 1, 5)),
            account.Info);
        Assert.Equal(
            [
                new DeviceState("1", "PC", DeviceFormFactor.COMPUTER, true, "Recife, Brazil", new(RelativeTimeKind.MinutesAgo, 3, null), false),
                new DeviceState("2", "Phone", DeviceFormFactor.PHONE, false, null, new(RelativeTimeKind.OnDate, null, new DateOnly(2026, 12, 1)), true),
            ],
            account.Devices!);
        Assert.Equal(
            [new AccountDetailsAction("notify", AccountDetailsMessage.DEVICE_SIGNED_OUT)],
            ReadLines<AccountDetailsAction>("account-details-actions.jsonl"));
        Assert.Equal(new RenameDeviceState("PC"), Read<RenameDeviceState>("rename-device-state.json"));
        Assert.Equal(
            new DeleteAccountState(DeleteAccountStatus.Asking, "DELETE", true, true, PurchaseStore.PLAY_STORE),
            Read<DeleteAccountState>("delete-account-state.json"));
        Assert.Equal(
            [new DeleteAccountAction(DeleteAccountAction.Error), new DeleteAccountAction(DeleteAccountAction.Deleted)],
            ReadLines<DeleteAccountAction>("delete-account-actions.jsonl"));
    }

    [Fact]
    public void Reads_the_profile_being_edited_the_bridge_writes()
    {
        Assert.Equal(new EditNameState(true, "Ana"), Read<EditNameState>("edit-name-state.json"));
        Assert.Equal([new EditNameAction("saved")], ReadLines<EditNameAction>("edit-name-actions.jsonl"));
        Assert.Equal(
            new PhotoSourceState("Ana", "https://example.com/ana.jpg", true, true),
            Read<PhotoSourceState>("photo-source-state.json"));
        Assert.Equal([new PhotoAction("notify", EditProfileMessage.PHOTO_REMOVED)], ReadLines<PhotoAction>("photo-actions.jsonl"));
        Assert.Equal(
            new CropPhotoState("C:/photo.jpg", 800, 600, 1.5, 1, 3, 10.5, -4, 90, -1, 1),
            Read<CropPhotoState>("crop-photo-state.json"));
    }

    [Fact]
    public void Writes_the_events_of_the_account_the_bridge_reads()
    {
        AssertWrites(
            "account-details-events.jsonl",
            AccountDetailsEvents.ToggleDevices,
            AccountDetailsEvents.RenameDevice("1"),
            AccountDetailsEvents.SignOutDevice("2"),
            AccountDetailsEvents.Logout,
            AccountDetailsEvents.Close);
        AssertWrites("rename-device-events.jsonl", NameEvents.Save("My PC"), NameEvents.Cancel);
        AssertWrites("edit-name-events.jsonl", NameEvents.Save("Ana Maria"), NameEvents.Cancel);
        AssertWrites(
            "delete-account-events.jsonl",
            DeleteAccountEvents.ChangeText("DELETE"),
            DeleteAccountEvents.Confirm,
            DeleteAccountEvents.Cancel);
        AssertWrites("edit-profile-events.jsonl", EditProfileEvents.ChangeName, EditProfileEvents.ChangePhoto, EditProfileEvents.Close);
        AssertWrites(
            "photo-source-events.jsonl",
            PhotoSourceEvents.UseProvider,
            PhotoSourceEvents.Remove,
            PhotoSourceEvents.OpenPicker,
            PhotoSourceEvents.Pick("C:/photo.jpg"),
            PhotoSourceEvents.Close);
        AssertWrites(
            "crop-photo-events.jsonl",
            CropPhotoEvents.Measure(320),
            CropPhotoEvents.Move(3.5, -2, 1),
            CropPhotoEvents.Zoom(2.5),
            CropPhotoEvents.FlipHorizontal,
            CropPhotoEvents.FlipVertical,
            CropPhotoEvents.Rotate,
            CropPhotoEvents.FailToDecode,
            CropPhotoEvents.Confirm,
            CropPhotoEvents.Cancel);
    }

    [Fact]
    public void Writes_the_events_of_the_profile_the_bridge_reads()
    {
        AssertWrites(
            "profile-events.jsonl",
            [
                .. Enum.GetValues<ProfileItem>().Select(ProfileEvents.Open),
                ProfileEvents.Login,
                ProfileEvents.Logout,
                ProfileEvents.OpenAccount,
                ProfileEvents.Edit,
                ProfileEvents.OpenPhoto,
                ProfileEvents.OpenSubscription,
            ]);
        AssertWrites(
            "theme-events.jsonl",
            PreferenceEvents.SelectTheme(AppTheme.SYSTEM),
            PreferenceEvents.SetSync(true),
            PreferenceEvents.Dismiss,
            PreferenceEvents.SelectContrast(AppContrast.High),
            PreferenceEvents.SetCoverAnimations(false));
        AssertWrites(
            "language-events.jsonl",
            PreferenceEvents.SelectLanguage("es"),
            PreferenceEvents.SetSync(false),
            PreferenceEvents.Dismiss);
        AssertWrites(
            "login-events.jsonl",
            LoginEvents.SignIn(LoginProvider.APPLE),
            LoginEvents.SignInToTestAccount(TestAccount.PRO),
            LoginEvents.Dismiss);
        AssertWrites(
            "login-nudge-events.jsonl",
            LoginNudgeEvents.Login,
            LoginNudgeEvents.Dismiss,
            LoginNudgeEvents.SetDontShowAgain(true));
        AssertWrites("logout-events.jsonl", LogoutEvents.Confirm, LogoutEvents.ConfirmUnsynced, LogoutEvents.Cancel);
    }

    [Fact]
    public void Writes_the_events_of_the_annotations_the_bridge_reads()
    {
        const string key = "NVI-GEN-1-3";
        AssertWrites(
            "annotations-events.jsonl",
            AnnotationsEvents.Back,
            AnnotationsEvents.Search("light"),
            AnnotationsEvents.SelectType(AnnotationTypeFilter.NOTES),
            AnnotationsEvents.SelectColor("teal"),
            AnnotationsEvents.OpenBooks,
            AnnotationsEvents.SelectBook(null),
            AnnotationsEvents.SelectBook("GEN"),
            AnnotationsEvents.OpenPeriods,
            AnnotationsEvents.SelectPeriod(AnnotationPeriod.LAST_7_DAYS),
            AnnotationsEvents.DismissMenu,
            AnnotationsEvents.ApplyRange(new DateOnly(2026, 12, 1), null),
            AnnotationsEvents.ApplyRange(new DateOnly(2026, 12, 1), new DateOnly(2026, 12, 5)),
            AnnotationsEvents.DismissRange,
            AnnotationsEvents.ClearFilters,
            AnnotationsEvents.Open(key),
            AnnotationsEvents.OpenItemMenu(key),
            AnnotationsEvents.DismissItemMenu,
            AnnotationsEvents.OpenInChapter(key),
            AnnotationsEvents.OpenNote(key),
            AnnotationsEvents.Share(key),
            AnnotationsEvents.Remove(key),
            AnnotationsEvents.ConfirmRemoval,
            AnnotationsEvents.CancelRemoval,
            AnnotationsEvents.UseVersion("NAA"));
    }

    [Fact]
    public void Reads_the_studies_the_bridge_writes()
    {
        Assert.Equal(
            new DayStudyCardState(new StudyOfferState(StudyOfferKind.Generate, false, 2, 3), 1, true),
            Read<DayStudyCardState>("day-study-card-state.json"));
        Assert.Equal(
            [new StudyNotice("offline"), new StudyNotice("limitReached"), new StudyNotice("wait", 2)],
            ReadLines<StudyNotice>("study-notices.jsonl"));
        var day = Read<DayStudyState>("day-study-state.json");
        Assert.Equal(("Genesis 1-3", new StudyFailureState(ConnectionCause.Offline), false), (day.PassageLabel, day.Failure, day.IsOpening));
        Assert.Equal(new StudyOfferState(StudyOfferKind.Locked, false, null, 3), day.Offer);
        Assert.Equal(("An overview", "A context"), (day.Study!.Overview, day.Study.Context));
        Assert.Equal(new StudyEntryState("Genesis 1", "The creation"), Assert.Single(day.Study.Chapters));
        Assert.Equal("A takeaway", Assert.Single(day.Study.Takeaways));
        Assert.Equal(new StudyEntryState("Author", "Moses"), Assert.Single(day.Study.Facts));
        Assert.Equal(new StudyEntryState("A question", "An answer"), Assert.Single(day.Study.Questions));
        var chapter = Read<ChapterStudyState>("chapter-study-state.json");
        Assert.Equal(("GEN", 3, true, 2), (chapter.BookId, chapter.ChapterNumber, chapter.IsStarting, chapter.Phase));
        Assert.Equal((new StudyFailureState(null), true), (chapter.Failure, chapter.Offer!.IsPro));
        Assert.Equal(("A summary", "A context"), (chapter.Study!.Summary, chapter.Study.Context));
        Assert.Equal(new OutlineSectionState(1, 7, "The fall"), Assert.Single(chapter.Study.Outline));
        Assert.Equal(["Adam", "Eden"], chapter.Study.PeopleAndPlaces);
        Assert.Equal(new KeyVerseState(15, 15, "The promise", "A verse"), chapter.Study.KeyVerse);
        Assert.Equal(new StudyReferenceState("EXO", 2, 1, 3), Assert.Single(chapter.Study.References));
        Assert.Equal("A question", Assert.Single(chapter.Study.Questions));
    }

    [Fact]
    public void Writes_the_study_events_the_bridge_reads()
    {
        AssertWrites("day-study-card-events.jsonl", StudyEvents.Open, StudyEvents.Seen);
        AssertWrites("day-study-events.jsonl", StudyEvents.Open, StudyEvents.Retry, StudyEvents.Back, StudyEvents.AskAi);
        AssertWrites(
            "chapter-study-events.jsonl",
            StudyEvents.Generate,
            StudyEvents.Retry,
            StudyEvents.OpenSection(1),
            StudyEvents.OpenReference(2),
            StudyEvents.ShareKeyVerse,
            StudyEvents.Back,
            StudyEvents.AskAi);
    }

    [Fact]
    public void Reads_the_completed_day_the_bridge_writes()
    {
        Assert.Equal(
            new CompletionState(new CompletedDayState(
                DayTiming.OVERDUE,
                new DateOnly(2026, 12, 25),
                "Genesis 1-3",
                ChapterCount: 3,
                new CompletedStudyState(CompletedStudyKind.Free, 2, 3),
                new ReminderOfferState(ReminderOfferKind.Offered, new TimeOnly(7, 0)))),
            Read<CompletionState>("completion-state.json"));
        Assert.Equal(
            [
                new CompletionAction("notify", CompletionMessage.OFFLINE),
                new CompletionAction("notify", CompletionMessage.NEVER_SHOW_CONFIRMATION),
                new CompletionAction(CompletionAction.Dismiss),
            ],
            ReadLines<CompletionAction>("completion-actions.jsonl"));
        Assert.Equal(
            new StudySuggestionState(true, StudySuggestionMode.BANNER, true),
            Read<StudySuggestionState>("study-suggestion-state.json"));
        Assert.Equal(
            [new BackgroundStudyState("a", "Genesis 1-3", 2, false), new BackgroundStudyState("b", "Genesis 4-6", 0, true)],
            Read<BackgroundStudiesState>("background-studies-state.json").Studies);
        Assert.Equal(4, Read<ReaderState>("reader-state.json").CompletedDay);
    }

    [Fact]
    public void Writes_the_completed_day_events_the_bridge_reads()
    {
        AssertWrites(
            "completion-events.jsonl",
            CompletionEvents.OpenStudy,
            CompletionEvents.NeverShowAgain,
            CompletionEvents.AcceptReminder,
            CompletionEvents.DeclineReminder,
            CompletionEvents.Close);
        AssertWrites("background-studies-events.jsonl", BackgroundStudiesEvents.Open("a"), BackgroundStudiesEvents.Dismiss("a"));
        AssertWrites(
            "study-suggestion-events.jsonl",
            StudySuggestionEvents.SetEnabled(false),
            StudySuggestionEvents.Select(StudySuggestionMode.DIALOG),
            PreferenceEvents.SetSync(true),
            PreferenceEvents.Dismiss);
    }

    [Fact]
    public void Reads_the_chat_the_bridge_writes()
    {
        var state = Read<ChatState>("chat-state.json");

        Assert.Equal(("c1", "Genesis 1-3", "Another question"), (state.ConversationId, state.ContextLabel, state.PendingQuestion));
        Assert.Equal(new ChatMessageState("m1", "A question", state.Messages[0].Quotes, true, false, false), state.Messages[0]);
        Assert.Equal(new ChatMessageState("m2", "It says In the beginning", state.Messages[1].Quotes, false, true, true), state.Messages[1]);
        Assert.Equal(new ChatQuoteState(8, 24), Assert.Single(state.Messages[1].Quotes));
        Assert.Equal(("A suggestion", "A draft"), (Assert.Single(state.Suggestions), state.Input));
        Assert.Equal((ChatInputMode.COOLDOWN, 12, 3), (state.InputMode, state.CooldownSeconds, state.RemainingFree));
        Assert.Equal((true, true, ChatFailure.RateLimited), (state.IsThinking, state.IsAnswering, state.Failure));
        Assert.Equal(("gen", true), (state.Query, state.HasConversations));
        Assert.Equal(ConversationGroupKind.Today, state.ConversationGroups[0].Kind);
        Assert.Equal(
            new ConversationState("c1", "A title", "A preview", new RelativeTimeState(RelativeTimeKind.HoursAgo, 2, null), true),
            Assert.Single(state.ConversationGroups[0].Conversations));
        var month = state.ConversationGroups[1];
        Assert.Equal((ConversationGroupKind.Month, 11, 2025), (month.Kind, month.Month, month.Year));
        Assert.Null(Assert.Single(month.Conversations).Preview);
        Assert.Equal([new ChatAction(ChatAction.ScrollToEnd)], ReadLines<ChatAction>("chat-actions.jsonl"));
    }

    [Fact]
    public void Writes_the_chat_events_the_bridge_reads()
    {
        AssertWrites(
            "chat-events.jsonl",
            ChatEvents.ChangeInput("A draft"),
            ChatEvents.Send("A question"),
            ChatEvents.AskSuggestion("A suggestion"),
            ChatEvents.Retry,
            ChatEvents.Subscribe,
            ChatEvents.OpenHistory,
            ChatEvents.Search("gen"),
            ChatEvents.StartConversation,
            ChatEvents.OpenConversation("c1"),
            ChatEvents.RenameConversation("c1", "A title"),
            ChatEvents.DeleteConversation("c1"),
            ChatEvents.Back);
    }

    [Fact]
    public void Reads_the_episodes_the_bridge_writes()
    {
        var state = Read<EpisodesState>("episodes-state.json");
        var episodes = state.Loaded!;

        Assert.Equal((EpisodesContent.Loaded, "genese 1", true), (state.Content, episodes.SearchQuery, episodes.HasFailedSeries));
        Assert.True(episodes.AreCoverAnimationsEnabled);
        Assert.Equal(new SearchSuggestionState("JOB", "Job"), Assert.Single(episodes.SearchCorrection!.Suggestions));
        Assert.Equal(new ReferenceNoticeState("Genesis", 99, null, 50), episodes.ReferenceNotice);
        Assert.Equal(
            new ContinueEpisodeState(
                "Genesis",
                2,
                "The fall",
                "https://example.com/2.webp",
                40,
                ContinueEpisodeKind.CONTINUE,
                true,
                12,
                EpisodeSuggestionReason.CONTINUE,
                true,
                false,
                new("Exodus", 1, "An enslaved people")),
            episodes.ContinueListening);
        Assert.Equal(
            new FoundEpisodeState(
                "GEN",
                "Genesis",
                new(1, "The creation", null, 1, 2, 12, 100, true, false, EpisodePlayback.PAUSED, EpisodeDownload.Downloading, 30)),
            Assert.Single(episodes.Episodes));
        var group = Assert.Single(episodes.Groups);
        Assert.Equal("pentateuch", group.Key);
        Assert.Equal(new("GEN", "Genesis", "https://example.com/gen.webp", 1, 4, 25, false, false, null), Assert.Single(group.Series));
        Assert.Equal(new("OBA", "Obadiah", null, 0, 0, 0, false, true, EpisodeBookAccess.FREE_INTRODUCTION), Assert.Single(episodes.SortedSeries));
        Assert.Equal([EpisodeFilter.OldTestament, EpisodeFilter.Downloaded], episodes.Filters);
        Assert.Equal(NameSortOrder.AlphabeticalDescending, episodes.SortOrder);
        Assert.Equal(
            [new EpisodeNotice(EpisodeNotice.PlaybackFailed), new EpisodeNotice(EpisodeNotice.DownloadFailed, true)],
            ReadLines<EpisodeNotice>("episode-notices.jsonl"));
    }

    [Fact]
    public void Reads_a_series_and_the_episode_playing_the_bridge_writes()
    {
        var series = Read<SeriesState>("series-state.json").Loaded!;

        Assert.Equal(("GEN", "Genesis", "https://example.com/gen.webp"), (series.BookId, series.Name, series.ImageUrl));
        Assert.True(series.AreCoverAnimationsEnabled);
        Assert.Equal((2, 2, 100, true, 2), (series.FinishedCount, series.EpisodeCount, series.Percent, series.IsFinished, series.CelebratedCount));
        Assert.Equal(new ContinueActionState(1, ContinueEpisodeKind.LISTEN_AGAIN), series.ContinueAction);
        Assert.Equal(12_582_912, series.Downloads!.TotalBytes);
        Assert.Equal(new("EXO", "Exodus", 3, "pt-BR", 12_582_912), Assert.Single(series.Downloads.Episodes));
        Assert.Equal([(true, null), (false, "The beginnings")], series.Parts.Select(part => (part.IsIntroduction, part.Title)));
        Assert.Equal(
            new(1, "Introduction to Genesis", "https://example.com/1.webp", null, null, 8, 100, true, false, EpisodePlayback.PLAYING, EpisodeDownload.Downloaded, 0),
            Assert.Single(series.Parts[0].Episodes));
        Assert.Equal(
            new BookSeriesState(true, false, new("GEN", "https://example.com/gen.webp", true, 0, 4, 0, false, new(1, ContinueEpisodeKind.START), true)),
            Read<BookSeriesState>("book-series-state.json"));
        Assert.Equal(
            new EpisodePlayingState("The creation", "Genesis", 1, EpisodePlayerStatus.PLAYING, 12.5f),
            Read<EpisodeBarState>("episode-bar-state.json").Playing);
    }

    [Fact]
    public void Reads_and_writes_the_subscription_as_the_bridge_does()
    {
        var subscription = Read<SubscriptionState>("subscription-state.json");
        Assert.Equal(SubscriptionContent.Loaded, subscription.Content);
        Assert.Equal(
            new LoadedSubscriptionState(
                SubscriptionPlan.MONTHLY,
                new DateOnly(2026, 12, 1),
                new DateOnly(2027, 1, 1),
                IsEndless: false,
                WillRenew: true,
                SubscriptionStore.WEB,
                SubscriptionManagement.PORTAL,
                HasManagePage: true,
                new PlanSwitchState(SubscriptionPlan.ANNUAL, "$29.99", 37),
                IsOffline: false,
                SubscriptionDialog.CONFIRM_PLAN_SWITCH),
            subscription.Loaded);
        Assert.Equal(Enum.GetValues<ProPerk>(), subscription.Perks);
        AssertWrites(
            "subscription-events.jsonl",
            SubscriptionEvents.Manage,
            SubscriptionEvents.SwitchPlan,
            SubscriptionEvents.ConfirmSwitch,
            SubscriptionEvents.CancelSubscription,
            SubscriptionEvents.ConfirmCancel,
            SubscriptionEvents.KeepPro,
            SubscriptionEvents.DismissDialog,
            SubscriptionEvents.SeePro,
            SubscriptionEvents.Back);
    }

    [Fact]
    public void Reads_and_writes_the_donations_as_the_bridge_does()
    {
        var state = Read<DonationState>("donation-state.json");

        Assert.Equal([(DonationSection.PIX, true), (DonationSection.GITHUB, false)], state.Sections.Select(section => (section.Kind, section.IsExpanded)));
        Assert.Equal([new DonationAddressState(DonationType.PIX, "a-key")], state.Sections[0].Addresses);
        Assert.Equal((0, DonationType.PIX), (state.Sections[1].Addresses.Count, state.Copied));
        Assert.Equal(
            [new DonationAction("copy", Text: "a-key"), new DonationAction("openLink", Url: "https://example.com")],
            ReadLines<DonationAction>("donation-actions.jsonl"));
        Assert.Equal("cXI=", Read<PixQrState>("pix-qr-state.json").Picture);
        AssertWrites(
            "donation-events.jsonl",
            DonationEvents.SetExpanded(DonationSection.BITCOIN, true),
            DonationEvents.OpenSponsors,
            DonationEvents.Copy(DonationType.BTC_LIGHTNING),
            DonationEvents.OpenPixQr,
            DonationEvents.Close);
    }

    [Fact]
    public void Reads_and_writes_the_paywall_as_the_bridge_does()
    {
        var state = Read<PaywallState>("paywall-state.json");

        Assert.Equal((PaywallContent.Loaded, 3, PaywallOperation.PURCHASE, "Stripe"), (state.Content, state.MaxFreeNotes, state.Operation, state.StoreName));
        Assert.Equal([new(PaywallPlan.Annual, "$29.99", 37, true), new(PaywallPlan.Monthly, "$3.99", null, false)], state.Plans);
        Assert.Equal(Enum.GetValues<PaywallFeature>(), state.Features);
        Assert.Equal(
            [
                new PaywallAction("openLink", Url: "https://example.com/checkout"),
                new PaywallAction("showError", Error: PaywallError.BROWSER_CHECKOUT_NOT_CONFIRMED, StoreName: "Stripe"),
            ],
            ReadLines<PaywallAction>("paywall-actions.jsonl"));
        AssertWrites(
            "paywall-events.jsonl",
            PaywallEvents.SelectPlan(PaywallPlan.Monthly),
            PaywallEvents.Subscribe,
            PaywallEvents.ReopenCheckout,
            PaywallEvents.Restore,
            PaywallEvents.Retry,
            PaywallEvents.OpenLegal(PaywallLegalLink.PRIVACY_POLICY),
            PaywallEvents.Back);
    }

    [Fact]
    public void Writes_the_episodes_events_the_bridge_reads()
    {
        AssertWrites(
            "episodes-events.jsonl",
            EpisodesEvents.Search("gen"),
            EpisodesEvents.SelectSuggestion("JOB"),
            EpisodesEvents.SubmitSearch,
            EpisodesEvents.OpenEpisode("GEN", 2),
            EpisodesEvents.OpenSeries("GEN"),
            EpisodesEvents.Continue,
            EpisodesEvents.ContinueWithPro,
            EpisodesEvents.Retry,
            EpisodesEvents.OpenFilters,
            EpisodesEvents.DismissFilters,
            EpisodesEvents.ToggleFilter(EpisodeFilter.InProgress),
            EpisodesEvents.OpenSort,
            EpisodesEvents.DismissSort,
            EpisodesEvents.SelectSortOrder(NameSortOrder.AlphabeticalAscending));
        AssertWrites(
            "series-events.jsonl",
            SeriesEvents.OpenEpisode(2),
            SeriesEvents.Continue,
            SeriesEvents.SetFinished(2, true),
            SeriesEvents.Download(2),
            SeriesEvents.CancelDownload(2),
            SeriesEvents.DeleteDownload(2),
            SeriesEvents.Celebrated(4),
            SeriesEvents.Retry,
            SeriesEvents.Back,
            SeriesEvents.DeleteListedDownload("EXO", 3, "pt-BR"),
            SeriesEvents.DeleteAllDownloads,
            SeriesEvents.OpenDownloads);
        AssertWrites("book-series-events.jsonl", BookSeriesEvents.Open, BookSeriesEvents.Continue);
        AssertWrites("episode-bar-events.jsonl", EpisodeBarEvents.Open, EpisodeBarEvents.PlayPause, EpisodeBarEvents.Close);
    }

    [Fact]
    public void Reads_the_episode_player_the_bridge_writes()
    {
        var state = Read<EpisodePlayerState>("episode-player-state.json");
        var player = state.Loaded!;

        Assert.True(state.IsTheaterOn);
        Assert.Equal(new StoppedEpisodeState("Genesis", 3, "The flood"), state.Stopped);
        Assert.Equal(("Genesis", 2, 16, "The fall", 3, 5), (player.BookName, player.EpisodeNumber, player.EpisodeCount, player.Title, player.FirstChapter, player.LastChapter));
        Assert.Equal((EpisodePlayerStatus.ENDED, true, true, 900.5), (player.Status, player.IsOffline, player.HasPicture, player.DurationSeconds));
        Assert.Equal((true, true, true, EpisodeVote.LIKE), (player.IsAudioOnly, player.IsTranscriptOpen, player.IsFinished, player.Vote));
        Assert.Equal(new TranscriptLineState(7, "Ana", 12.5, "A line"), Assert.Single(player.Transcript));
        Assert.Equal(new EpisodePartState(7, "The garden", 12.5), Assert.Single(player.Parts));
        Assert.Equal(2, Assert.Single(player.Episodes).Number);
        Assert.Equal((EpisodeDownload.Downloading, 30, "https://example.com/e/gen/2"), (player.Download, player.DownloadPercent, player.ShareLink));
        Assert.Equal((true, new NextEpisodeState(3, "The flood", true), 5, 16), (player.HasPrevious, player.Next, player.CountdownSeconds, player.CelebratedCount));
        var settings = player.Settings;
        Assert.Equal((true, false, true, "pt-BR", 1.25f), (settings.AreSubtitlesOn, settings.AreSpeakerNamesOn, settings.IsAutoPlayOn, settings.Language, settings.Speed));
        Assert.Equal(["pt-BR", "en"], settings.Languages);
        Assert.Equal([1f, 1.25f], settings.Speeds);
        Assert.Equal((SleepTimerOption.FIFTEEN_MINUTES, 2), (settings.SleepTimer, settings.SleepTimerOptions.Count));
        var shortcut = Assert.Single(player.Shortcuts);
        Assert.Equal((PlayerShortcut.PLAY_PAUSE, "space k", true), (shortcut.Shortcut, string.Join(' ', shortcut.Keys), player.IsShortcutListOpen));

        var actions = ReadLines<EpisodePlayerAction>("episode-player-actions.jsonl").ToArray();
        var frame = actions[0].Frame!;
        Assert.Equal((12.5, "Ana", 7, 0, 899L), (frame.PositionSeconds, frame.SpeakerName, frame.LineNumber, frame.PartIndex, frame.SleepTimerSeconds));
        Assert.Equal((new StageSubtitleState("A line", "Ana"), "https://example.com/e/gen/2?t=12"), (frame.Subtitle, frame.ShareLinkAtPosition));
        Assert.Equal(new StageSceneState("a.webp@10.0", "https://example.com/a.webp", SceneMotion.ZOOM_IN, 0.25), Assert.Single(frame.Scenes));
        Assert.True(StageElements.AreSame(
            Assert.Single(frame.Elements),
            new(
                StageElementKind.Quote,
                "A kicker",
                "A verse",
                "Genesis 3:1",
                [new("Day 1", [new("Light", "Morning")])],
                [1],
                [new("An item", null)])));
        Assert.Equal(new EpisodeNotice(EpisodeNotice.DownloadFailed, true), actions[1].Notice);
    }

    [Fact]
    public void Writes_the_episode_player_events_the_bridge_reads() => AssertWrites(
        "episode-player-events.jsonl",
        EpisodePlayerEvents.PlayPause,
        EpisodePlayerEvents.SkipBackward,
        EpisodePlayerEvents.SkipForward,
        EpisodePlayerEvents.Seek(12.5),
        EpisodePlayerEvents.Retry,
        EpisodePlayerEvents.Replay,
        EpisodePlayerEvents.PreviousEpisode,
        EpisodePlayerEvents.NextEpisode,
        EpisodePlayerEvents.CancelCountdown,
        EpisodePlayerEvents.OpenEpisode(2),
        EpisodePlayerEvents.OpenLine(7),
        EpisodePlayerEvents.OpenPart(7),
        EpisodePlayerEvents.OpenReference("Genesis 3:1"),
        EpisodePlayerEvents.SetAudioOnly(true),
        EpisodePlayerEvents.SetTranscriptOpen(true),
        EpisodePlayerEvents.SetSubtitles(false),
        EpisodePlayerEvents.SetSpeakerNames(true),
        EpisodePlayerEvents.SetAutoPlay(false),
        EpisodePlayerEvents.SelectLanguage("pt-BR"),
        EpisodePlayerEvents.SetSpeed(1.25f),
        EpisodePlayerEvents.SetSleepTimer(SleepTimerOption.END_OF_CHAPTER),
        EpisodePlayerEvents.Vote(EpisodeVote.DISLIKE),
        EpisodePlayerEvents.SetFinished(2, true),
        EpisodePlayerEvents.Download(2),
        EpisodePlayerEvents.CancelDownload(2),
        EpisodePlayerEvents.DeleteDownload(2),
        EpisodePlayerEvents.LinkCopied(true),
        EpisodePlayerEvents.PressShortcut(PlayerShortcut.SKIP_FORWARD, true),
        EpisodePlayerEvents.PressPercent(30),
        EpisodePlayerEvents.OpenShortcutList,
        EpisodePlayerEvents.DismissShortcutList,
        EpisodePlayerEvents.Celebrated(16),
        EpisodePlayerEvents.SetShown(true),
        EpisodePlayerEvents.SetVisible(false),
        EpisodePlayerEvents.Back,
        EpisodePlayerEvents.SetTheater(true));

    [Fact]
    public void Reads_the_audio_the_bridge_writes()
    {
        var session = Read<MiniPlayerState>("mini-player-state.json").Session!;

        Assert.Equal(("GEN", 3, 4, "A verse"), (session.BookId, session.ChapterNumber, session.VerseNumber, session.VerseText));
        Assert.Equal(new ListeningWordState(ListeningWordTarget.VERSE, 2, 7), session.Word);
        Assert.Equal((3, 24, ListeningStatus.PLAYING, 0.5), (session.VerseIndex, session.VerseCount, session.Status, session.Progress));
        Assert.Equal(("1:05", "2:10", "3:15", "NVI"), (session.Elapsed, session.Remaining, session.Total, session.Version));
        Assert.Equal("nvi-id", session.VersionId);
        Assert.Equal((new ListeningDayState(2, 3), new ChapterLinkState("GEN", 4)), (session.Day, session.LockedChapter));
        Assert.Equal([new MiniPlayerAction(MiniPlayerAction.SleepTimerEnded)], ReadLines<MiniPlayerAction>("mini-player-actions.jsonl"));

        var player = Read<PlayerState>("player-state.json");
        Assert.Equal((session, new ChapterLinkState("GEN", 2), session.LockedChapter), (player.Session, player.Previous, player.Next));
        Assert.Equal((1.25, true, false), (player.Speed, player.IsAutoNextOn, player.IsWordHighlightOn));
        Assert.Equal([0.75, 1.25], player.Speeds);
        Assert.Equal(new SleepTimerState(SleepTimerOption.FIFTEEN_MINUTES, "14:59"), player.SleepTimer);

        Assert.Equal(
            new ReaderListeningState(true, session, new ChapterLinkState("GEN", 2), new ChapterLinkState("GEN", 3)),
            Read<ReaderListeningState>("reader-listening-state.json"));
    }

    [Fact]
    public void Writes_the_audio_events_the_bridge_reads()
    {
        AssertWrites(
            "mini-player-events.jsonl",
            ListeningEvents.Open,
            ListeningEvents.PlayPause,
            ListeningEvents.NextVerse,
            ListeningEvents.Solve,
            ListeningEvents.Unlock,
            ListeningEvents.Close);
        AssertWrites(
            "player-events.jsonl",
            ListeningEvents.PlayPause,
            ListeningEvents.PreviousVerse,
            ListeningEvents.NextVerse,
            ListeningEvents.PreviousChapter,
            ListeningEvents.NextChapter,
            ListeningEvents.Seek(0.5),
            ListeningEvents.SetSpeed(1.25),
            ListeningEvents.SetSleepTimer(SleepTimerOption.END_OF_CHAPTER),
            ListeningEvents.SetAutoNext(true),
            ListeningEvents.SetWordHighlight(false),
            ListeningEvents.Solve,
            ListeningEvents.Unlock,
            ListeningEvents.Back);
        AssertWrites("reader-listening-events.jsonl", ListeningEvents.Listen("GEN", 3), ListeningEvents.DismissFinished);
    }

    [Fact]
    public void Reads_what_was_past_what_is_free()
    {
        var limit = Read<ProLimitState>("pro-limit-state.json");

        Assert.Equal(ProLimitReason.CHAPTER_LISTENING_FREE_LIMIT, limit.Reason);
        var strings = Recorder.Texts().Strings;
        // Each has its own words, which exist.
        var bodies = Enum.GetValues<ProLimitReason>().Select(reason => strings.Get(new ProLimitState(reason).TextNames.Body)).ToArray();
        Assert.Equal(bodies.Length, bodies.Distinct().Count());
        Assert.StartsWith("Free listening comes back tomorrow.", strings.Get(limit.TextNames.Body), StringComparison.Ordinal);
        Assert.Equal("paywall_teaser_chapter_listening_limit_dismiss", limit.TextNames.Dismiss);
        // What is only a style of its own offers the free one instead.
        Assert.Equal(
            ["Not now", "Not now", "Not now", "Not now", "Use the free colors", "Use the free styles"],
            Enum.GetValues<ProLimitReason>().Select(reason => strings.Get(new ProLimitState(reason).TextNames.Dismiss)));
    }

    [Fact]
    public void Reads_the_release_notes_the_bridge_writes()
    {
        var notes = Read<ReleaseNotesState>("release-notes-state.json");

        Assert.Equal((ReleaseNotesContent.Loaded, ReleaseNotesTab.LATEST), (notes.Content, notes.Tab));
        Assert.Equal([ReleaseNotesTab.PAST_VERSIONS, ReleaseNotesTab.LATEST, ReleaseNotesTab.UPCOMING], notes.Tabs);
        var release = Assert.Single(notes.Releases);
        Assert.Equal(("2.18.0", ReleaseType.LATEST, true), (release.Version, release.Type, release.HasPage));
        Assert.Equal(new RelativeTimeState(RelativeTimeKind.DaysAgo, 3, null), release.Date);
        Assert.Equal(["A change", "Another change"], release.Changes);
        Assert.Equal([new LinkAction("openLink", "https://example.com")], ReadLines<LinkAction>("link-actions.jsonl"));
        AssertWrites(
            "release-notes-events.jsonl",
            ReleaseNotesEvents.SelectTab(ReleaseNotesTab.UPCOMING),
            ReleaseNotesEvents.OpenRelease("2.18.0"),
            ReleaseNotesEvents.OpenAll,
            ReleaseNotesEvents.Back);
    }

    [Fact]
    public void Reads_the_legal_text_the_bridge_writes()
    {
        var legal = Read<LegalState>("legal-state.json");
        var link = new LegalLinkState(null, LegalPageKind.TERMS_OF_SERVICE, "keep");

        Assert.Equal((LegalPageKind.PRIVACY_POLICY, "Privacy Policy", new DateOnly(2026, 11, 5)), (legal.Page, legal.Title, legal.Updated));
        Assert.Equal((0, false), (legal.Focus, legal.HasFailed));
        Assert.Equal(
            [LegalBlockKind.Section, LegalBlockKind.Paragraph, LegalBlockKind.Bullets, LegalBlockKind.Callout, LegalBlockKind.Table],
            legal.Blocks.Select(block => block.Kind));
        Assert.Equal([new LegalSpanState("See the ", false, null), new LegalSpanState("terms", true, link)], legal.Blocks[1].Text);
        Assert.Equal("An item", Assert.Single(Assert.Single(legal.Blocks[2].Lines)).Text);
        Assert.Equal((LegalBlockKind.Heading, "Summary"), (Assert.Single(legal.Blocks[3].Blocks).Kind, legal.Blocks[3].Text[0].Text));
        Assert.Equal(["Purpose", "Data", "Sync", "Email"], legal.Blocks[4].Rows.SelectMany(row => row).Select(cell => cell[0].Text));
        Assert.Equal(
            [new LegalAction("openLink", "https://example.com"), new LegalAction(LegalAction.ScrollTo, Block: 2), new LegalAction(LegalAction.ScrollTo)],
            ReadLines<LegalAction>("legal-actions.jsonl"));
        AssertWrites(
            "legal-events.jsonl",
            LegalEvents.OpenLink(new LegalLinkState("https://example.com", null, null)),
            LegalEvents.OpenLink(link),
            LegalEvents.OpenLink(new LegalLinkState(null, null, "keep")),
            LegalEvents.Retry,
            LegalEvents.Back);
    }

    [Fact]
    public void Reads_the_help_the_bridge_writes()
    {
        Assert.Equal(
            new SupportState("support@example.com", "2.18.0", "pt-BR", "ana@example.com", true, true),
            Read<SupportState>("support-state.json"));
        Assert.Equal(
            [
                new SupportAction("write", Url: "mailto:support@example.com"),
                new SupportAction("whatsApp", Url: "https://wa.me/5500000000000?text=Hi"),
                new SupportAction("copy", Text: "support@example.com"),
            ],
            ReadLines<SupportAction>("support-actions.jsonl"));
        AssertWrites("support-events.jsonl", HelpEvents.WriteToSupport, HelpEvents.OpenSupportWhatsApp, HelpEvents.CopySupportEmail, HelpEvents.Cancel);
        Assert.Equal(new WatchState("K7M2QD", WatchStatus.INVALID_CODE, true, false), Read<WatchState>("watch-state.json"));
        Assert.Equal([new WatchAction("connected", "A watch")], ReadLines<WatchAction>("watch-actions.jsonl"));
        AssertWrites("watch-events.jsonl", HelpEvents.ChangeWatchCode("k7m 2qd"), HelpEvents.ConnectWatch, HelpEvents.Cancel);
        Assert.Equal(new MobileAppState("AAEC"), Read<MobileAppState>("mobile-app-state.json"));
        AssertWrites(
            "mobile-app-events.jsonl",
            HelpEvents.OpenStore(MobileStore.PLAY_STORE),
            HelpEvents.OpenStore(MobileStore.APP_STORE),
            HelpEvents.Cancel);
    }

    [Fact]
    public void Reads_the_reminders_the_bridge_writes()
    {
        var reminders = Read<RemindersState>("reminders-state.json");

        Assert.Equal(new TimeOnly(8, 30), reminders.Time);
        Assert.Equal([new DateOnly(2026, 12, 26), new DateOnly(2026, 12, 27)], reminders.UnreadDates!);
        var planned = Assert.Single(reminders.Planned);
        Assert.Equal((new DateOnly(2026, 12, 27), ReadingPlanType.BOOKS), (planned.Date, planned.Plan));
        Assert.Equal((1, 3, 3, 364), (planned.WeekNumber, planned.DayNumber, planned.DayIndex, planned.DayCount));
        Assert.Equal([new PassageState("GEN", "7-9")], planned.Passages);
        Assert.Equal((ReminderMessageKind.KEEP_STREAK, 2), (planned.Message, planned.StreakDays));
        AssertWrites(
            "reminders-events.jsonl",
            ReminderEvents.SetAllowed(true),
            ReminderEvents.Press(new ReminderLink(ReadingPlanType.BOOKS, 1, 3)),
            ReminderEvents.Press(new ReminderLink(ReadingPlanType.BOOKS, 1, 3, ReminderButton.MarkRead)),
            ReminderEvents.Press(new ReminderLink(ReadingPlanType.BOOKS, 1, 3, ReminderButton.Snooze)));
        Assert.Equal(
            [
                new ReminderLink(ReadingPlanType.BOOKS, 1, 3, ReminderButton.MarkRead),
                new ReminderLink(ReadingPlanType.BOOKS, 1, 3, ReminderButton.Snooze),
            ],
            ReadLines<JsonElement>("reminders-actions.jsonl").Select(RemindersAction.AnsweredBy));
        Assert.Equal(new DateTime(2026, 12, 26, 9, 30, 15), reminders.Snoozed!.Until);
        Assert.Equal(
            (new DateOnly(2026, 12, 26), 2, ReminderMessageKind.TODAY),
            (reminders.Snoozed.Reminder.Date, reminders.Snoozed.Reminder.DayNumber, reminders.Snoozed.Reminder.Message));

        Assert.Equal(new ReadingReminderState(true, new TimeOnly(8, 30), false), Read<ReadingReminderState>("reading-reminder-state.json"));
        Assert.Equal(
            [new ReadingReminderAction(ReadingReminderAction.OpenSettings)],
            ReadLines<ReadingReminderAction>("reading-reminder-actions.jsonl"));
        AssertWrites(
            "reading-reminder-events.jsonl",
            ReminderEvents.SetOn(true),
            ReminderEvents.SetTime(new TimeOnly(21, 5)),
            ReminderEvents.OpenSettings,
            ReminderEvents.Resume,
            ReminderEvents.Dismiss);
    }

    [Fact]
    public void Reads_the_downloads_the_bridge_writes()
    {
        Assert.Equal(new DownloadsState(0.5f), Read<DownloadsState>("downloads-state.json"));
        Assert.Equal(
            [
                new DownloadsAction(DownloadsAction.VersionEnded, "version-nvi", Name: "NVI", IsSuccess: true),
                new DownloadsAction(DownloadsAction.EpisodeEnded, "episode-GEN-3-ENGLISH", BookId: "GEN", Episode: 3),
                new DownloadsAction(DownloadsAction.Dismiss, "version-nvi"),
                new DownloadsAction(DownloadsAction.DismissEpisodes),
            ],
            ReadLines<DownloadsAction>("downloads-actions.jsonl"));
        AssertWrites(
            "downloads-events.jsonl",
            DownloadsEvents.Open(new DownloadLink(null, IsSuccess: false)),
            DownloadsEvents.Open(new DownloadLink("GEN", IsSuccess: true)));
    }

    [Fact]
    public void Reads_the_requests_to_the_store_the_bridge_writes() =>
        Assert.Equal(
            [
                new StoreRequest(StoreRequest.Key, Id: 3, Ticket: "the.store.ticket"),
                new StoreRequest(StoreRequest.Review, Id: 4),
                new StoreRequest(StoreRequest.CheckForUpdate, Id: 5),
                new StoreRequest(StoreRequest.Update, Id: 6),
                new StoreRequest(StoreRequest.Install, Id: 7),
            ],
            ReadLines<StoreRequest>("store-requests.jsonl"));

    [Fact]
    public void Writes_the_answers_of_the_store_the_bridge_reads() =>
        AssertWrites(
            "store-answers.jsonl",
            StoreAnswers.Key(3, "the.store.key"),
            StoreAnswers.Key(4, null),
            StoreAnswers.Review(5, true),
            StoreAnswers.CheckForUpdate(6, StoreUpdateCheck.Available, "2.18.0"),
            StoreAnswers.CheckForUpdate(7, StoreUpdateCheck.UpToDate, null),
            StoreAnswers.Update(8, StoreUpdateDownload.Downloaded));

    [Fact]
    public void Reads_the_audio_commands_the_bridge_writes()
    {
        Assert.Equal(
            [
                new AudioCommand(AudioCommand.Play, PlaybackId: 3, Take: 7, File: @"C:\audio\gen-1.mp3", Position: 1500, Speed: 1.25),
                new AudioCommand(AudioCommand.Play, PlaybackId: 4, Take: 8, Url: "https://example.com/audio.m4a?grant=a"),
                new AudioCommand(AudioCommand.Seek, Take: 9, Position: 2500),
                new AudioCommand(AudioCommand.SetSpeed, Take: 10, Speed: 1.5),
                new AudioCommand(AudioCommand.Pause, Take: 11),
                new AudioCommand(AudioCommand.Release),
                new AudioCommand(
                    AudioCommand.Show,
                    Title: "Genesis 1",
                    Subtitle: "NVI",
                    ArtworkUrl: "https://example.com/cover.webp",
                    ArtworkKey: "cover",
                    CanSkip: true,
                    Elapsed: 5000,
                    Total: 60000,
                    IsLoaded: true),
                new AudioCommand(AudioCommand.Hide),
            ],
            ReadLines<AudioCommand>("audio-commands.jsonl"));
        AssertWrites(
            "audio-events.jsonl",
            AudioEvents.Position(7, TimeSpan.FromMilliseconds(1750.4), isAdvancing: true),
            AudioEvents.Ended(3),
            AudioEvents.Failed(3, isFileUnreadable: true),
            AudioEvents.Press(MediaButton.Next));
    }

    [Fact]
    public void Refuses_a_state_without_a_field()
    {
        Assert.Throws<JsonException>(() =>
            JsonSerializer.Deserialize<AppState>("""{"theme":"DARK","locale":"en"}""", BridgeJson.Options));
    }

    [Fact]
    public void Agrees_with_the_bridge_on_a_cover()
    {
        Assert.Equal(
            new CoverState("RUT", CoverKind.BOOK_HEADER, "colored", null),
            Read<CoverState>("cover-state.json"));
        AssertWrites("cover-events.jsonl", CoverEvents.Show("RUT", CoverKind.BOOK_HEADER));
    }

    [Fact]
    public void Agrees_with_the_bridge_on_the_connection()
    {
        Assert.Equal(
            new ConnectionState(ConnectionCause.SlowNetwork, IsSessionLost: true),
            Read<ConnectionState>("connection-state.json"));
        Assert.Equal([new ConnectionAction(ConnectionAction.Fixed, 3)], ReadLines<ConnectionAction>("connection-actions.jsonl"));
        AssertWrites(
            "connection-events.jsonl",
            ConnectionEvents.ChangeFailureScreen(true),
            ConnectionEvents.Login,
            ConnectionEvents.Understand,
            ConnectionEvents.OpenTrouble(ConnectionCause.Server),
            ConnectionEvents.Watch(3, ConnectionCause.CaptivePortal, isCostly: true),
            ConnectionEvents.Unwatch(3));
    }

    [Fact]
    public void Agrees_with_the_bridge_on_the_connection_trouble()
    {
        Assert.Equal(
            new ConnectionTroubleState(ConnectionCause.Unconfirmed, true, 1_790_000_000_000, IsRetrying: true),
            Read<ConnectionTroubleState>("connection-trouble-state.json"));
        Assert.Equal(
            [new ConnectionTroubleAction(ConnectionTroubleAction.OpenFix, ConnectionCause.WrongClock)],
            ReadLines<ConnectionTroubleAction>("connection-trouble-actions.jsonl"));
        AssertWrites(
            "connection-trouble-events.jsonl",
            ConnectionTroubleEvents.Retry,
            ConnectionTroubleEvents.Fix,
            ConnectionTroubleEvents.ReturnedFromFix,
            ConnectionTroubleEvents.Dismiss);
    }

    private static void AssertWrites(string file, params object[] events) => Assert.Equal(
        File.ReadAllLines(PathOf(file)),
        events.Select(screenEvent => JsonSerializer.Serialize(screenEvent, BridgeJson.Options)));

    private static IEnumerable<T> ReadLines<T>(string file) => File.ReadAllLines(PathOf(file))
        .Select(line => JsonSerializer.Deserialize<T>(line, BridgeJson.Options)!);

    private static T Read<T>(string file) =>
        JsonSerializer.Deserialize<T>(File.ReadAllText(PathOf(file)), BridgeJson.Options)!;

    [Fact]
    public void Knows_every_login_error_the_bridge_writes() =>
        Assert.Equal(Enum.GetValues<LoginError>(), ReadLines<LoginError>("login-errors.jsonl"));

    internal static string PathOf(string file) => Path.Combine(AppContext.BaseDirectory, "contract", file);
}
