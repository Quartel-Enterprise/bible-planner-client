using System.Collections.ObjectModel;
using BiblePlanner.Client.App;
using BiblePlanner.Client.Connection;
using BiblePlanner.Client.Localization;
using BiblePlanner.Client.Versions;

namespace BiblePlanner.Client.Reader;

/// <summary>The reader: draws nothing, only turns the shared state into what the page binds to.</summary>
public sealed class ReaderPageModel(Func<object, Task> send) : Observable
{
    private readonly LeaveOnce _leave = new(send, ReaderEvents.Back, TimeProvider.System);
    private ReaderState? _state;
    private AppTexts? _texts;
    private ChapterLinkState? _visible;
    private ChapterLinkState? _startReachedAt;
    private ChapterLinkState? _endReachedAt;
    private bool _isLoading = true;
    private bool _isLoaded;
    private bool _isRead;
    private bool _hasReadButton;
    private bool _hasLinks;
    private bool _isLoadingPrevious;
    private bool _isLoadingNext;
    private string _title = "";
    private string _version = "";
    private string _versionName = "";
    private string _readText = "";
    private string _studyName = "";
    private string _previous = "";
    private string _next = "";
    private string _error = "";
    private ConnectionFailure? _connection;
    private string _downloadStatus = "";
    private string _downloadText = "";
    private double _downloadProgress;
    private bool _isMissing;
    private bool _isOpeningStudy;
    private int? _completedDay;

    public ReaderStyle Style { get; } = new();
    public ObservableCollection<ReaderChapterModel> Chapters { get; } = [];
    public bool IsLoading { get => _isLoading; private set => Set(ref _isLoading, value); }
    public bool IsLoaded { get => _isLoaded; private set => Set(ref _isLoaded, value); }

    /// <summary>The chapter at the top of the text.</summary>
    public string Title { get => _title; private set => Set(ref _title, value); }

    /// <summary>The Bible version's abbreviation, empty while it loads.</summary>
    public string Version { get => _version; private set => Set(ref _version, value); }

    /// <summary>What a screen reader says for the button that changes the version.</summary>
    public string VersionName { get => _versionName; private set => Set(ref _versionName, value); }

    public bool IsRead { get => _isRead; private set => Set(ref _isRead, value); }
    public string ReadText { get => _readText; private set => Set(ref _readText, value); }

    /// <summary>What the bar says for the study of the chapter being read, with what is left for free.</summary>
    public string StudyName { get => _studyName; private set => Set(ref _studyName, value); }

    /// <summary>Not while reading vertically, where each chapter ends with its own.</summary>
    public bool HasReadButton { get => _hasReadButton; private set => Set(ref _hasReadButton, value); }

    /// <summary>Whether to name the chapters around this one under the text.</summary>
    public bool HasLinks { get => _hasLinks; private set => Set(ref _hasLinks, value); }

    /// <summary>The chapter before, empty at the Bible's start.</summary>
    public string Previous { get => _previous; private set => Set(ref _previous, value); }

    /// <summary>The chapter after, empty at the Bible's end.</summary>
    public string Next { get => _next; private set => Set(ref _next, value); }

    public bool IsLoadingPrevious { get => _isLoadingPrevious; private set => Set(ref _isLoadingPrevious, value); }
    public bool IsLoadingNext { get => _isLoadingNext; private set => Set(ref _isLoadingNext, value); }

    /// <summary>Why there is no text; empty when there is, or while it loads.</summary>
    public string Error { get => _error; private set => Set(ref _error, value); }

    /// <summary>What keeps the chapter from downloading; null while nothing does.</summary>
    public ConnectionFailure? Connection { get => _connection; private set => Set(ref _connection, value); }

    /// <summary>Whether what is wrong is that the chapter isn't on this device.</summary>
    public bool IsMissing { get => _isMissing; private set => Set(ref _isMissing, value); }

    /// <summary>How the version's download goes, empty when none is in progress.</summary>
    public string DownloadStatus { get => _downloadStatus; private set => Set(ref _downloadStatus, value); }

    /// <summary>From 0 to 100.</summary>
    public double DownloadProgress { get => _downloadProgress; private set => Set(ref _downloadProgress, value); }

    /// <summary>What starts or resumes the download, empty while it goes.</summary>
    public string DownloadText { get => _downloadText; private set => Set(ref _downloadText, value); }

    /// <summary>Whether a study was asked for and is still on its way.</summary>
    public bool IsOpeningStudy { get => _isOpeningStudy; private set => Set(ref _isOpeningStudy, value); }

    /// <summary>The day whose study to suggest under the text, null for none.</summary>
    public int? CompletedDay { get => _completedDay; private set => Set(ref _completedDay, value); }

    /// <summary>The chapter being read, null while none was told.</summary>
    public ChapterLinkState? ShownChapter => Shown()?.Chapter
        ?? (_state is { } state ? new ChapterLinkState(state.BookId, state.ChapterNumber) : null);

    /// <summary>The verses to scroll to; <see cref="FinishFocusAsync"/> once they were shown.</summary>
    public VerseFocusState? Focus => IsLoaded ? _state?.Focus : null;

    public void UpdateTexts(AppTexts texts)
    {
        _texts = texts;
        Draw();
    }

    public void Update(ReaderState state)
    {
        _state = state;
        Draw();
    }

    /// <summary>The chapter now at the top of the text.</summary>
    public Task ShowChapterAsync(ReaderChapterModel chapter)
    {
        if (chapter.Chapter == _visible) return Task.CompletedTask;
        _visible = chapter.Chapter;
        Title = chapter.Title;
        StudyName = chapter.StudyName;
        return send(ReaderEvents.ShowChapter(chapter.Chapter.BookId, chapter.Chapter.ChapterNumber));
    }

    /// <summary>The text is near its start, where vertical reading adds the chapter before; asked once per chapter.</summary>
    public Task ReachStartAsync()
    {
        if (!CanGrow || Chapters[0].Chapter == _startReachedAt) return Task.CompletedTask;
        _startReachedAt = Chapters[0].Chapter;
        return send(ReaderEvents.ReachStart);
    }

    /// <summary>The text is near its end, where vertical reading adds the chapter after; asked once per chapter.</summary>
    public Task ReachEndAsync()
    {
        if (!CanGrow || Chapters[^1].Chapter == _endReachedAt) return Task.CompletedTask;
        _endReachedAt = Chapters[^1].Chapter;
        return send(ReaderEvents.ReachEnd);
    }

    public Task ToggleReadAsync() => _state is { } state
        ? send(ReaderEvents.ToggleRead(state.BookId, state.ChapterNumber))
        : Task.CompletedTask;

    public Task ToggleReadAsync(ReaderChapterModel chapter) =>
        send(ReaderEvents.ToggleRead(chapter.Chapter.BookId, chapter.Chapter.ChapterNumber));

    public Task MarkHeardAsync(ChapterLinkState chapter) =>
        send(ReaderEvents.MarkHeard(chapter.BookId, chapter.ChapterNumber));

    /// <summary>What a click does to the selection, as in the lists of Windows; null for a finger, which has no keys to hold.</summary>
    public static VersePick? PickOf(bool isTouch, bool isControlHeld, bool isShiftHeld) => (isTouch, isShiftHeld, isControlHeld) switch
    {
        (true, _, _) => null,
        (_, true, _) => VersePick.RANGE,
        (_, _, true) => VersePick.TOGGLE,
        _ => VersePick.ONLY,
    };

    public Task ClickVerseAsync(ReaderChapterModel chapter, int verseNumber, VersePick? pick) =>
        send(ReaderEvents.ClickVerse(chapter.Chapter.BookId, chapter.Chapter.ChapterNumber, verseNumber, pick));

    public Task ClickWordAsync(ReaderChapterModel chapter, WordPosition position, VersePick? pick) =>
        send(ReaderEvents.ClickWord(chapter.Chapter.BookId, chapter.Chapter.ChapterNumber, position, pick));

    public Task HoldWordAsync(ReaderChapterModel chapter, WordPosition position) =>
        send(ReaderEvents.HoldWord(chapter.Chapter.BookId, chapter.Chapter.ChapterNumber, position));

    public Task DragPhraseAsync(ReaderChapterModel chapter, WordPosition start, WordPosition end) =>
        send(ReaderEvents.DragPhrase(chapter.Chapter.BookId, chapter.Chapter.ChapterNumber, start, end));

    public Task OpenNoteAsync(ReaderChapterModel chapter, VerseModel verse) =>
        send(ReaderEvents.OpenNote(chapter.Chapter.BookId, chapter.Chapter.ChapterNumber, verse.Number));

    /// <summary>Opens the study of the chapter being read.</summary>
    public Task OpenStudyAsync() => ShownChapter is { } chapter
        ? OpenStudyAsync(chapter, StudyEntry.TOP_BAR)
        : Task.CompletedTask;

    public Task OpenStudyAsync(ReaderChapterModel chapter) => OpenStudyAsync(chapter.Chapter, StudyEntry.CHAPTER_END);

    public Task OpenPreviousAsync() => send(ReaderEvents.OpenPrevious);

    public Task OpenNextAsync() => send(ReaderEvents.OpenNext);

    public Task OpenAppearanceAsync() => send(ReaderEvents.OpenAppearance);

    public Task StepRulerAsync(int delta) => send(ReaderEvents.StepRuler(delta));

    public Task DismissRulerAsync() => send(ReaderEvents.DismissRuler);

    public Task OpenVersionsAsync() => send(ReaderEvents.OpenVersions);

    public Task OpenAnnotationsAsync() => send(ReaderEvents.OpenAnnotations);

    public Task DownloadAsync() => send(ReaderEvents.Download);

    public Task ReadDownloadedAsync() => send(ReaderEvents.ReadDownloaded);

    /// <summary>The connection is back: what waited for it goes on.</summary>
    public Task ResumeDownloadAsync() => send(ReaderEvents.ConnectionFixed);

    public Task RetryAsync() => send(ReaderEvents.Retry);

    public Task FinishFocusAsync() => send(ReaderEvents.FinishFocus);

    public Task DismissCompletionAsync() => send(ReaderEvents.DismissCompletion);

    public Task GoBackAsync() => _leave.LeaveAsync();

    /// <summary>Marks the verses a link led to for a moment.</summary>
    public static void Flash(IEnumerable<VerseModel> verses, bool isFlashing)
    {
        foreach (var verse in verses) verse.IsFlashing = isFlashing;
    }

    private bool CanGrow => IsLoaded && Chapters.Count > 0 && _state?.Settings.IsVerticalReadingEnabled == true;

    // The chapter at the top of the text, null before the first one was told.
    private ReaderChapterModel? Shown() => Chapters.FirstOrDefault(chapter => chapter.Chapter == _visible);

    private Task OpenStudyAsync(ChapterLinkState chapter, StudyEntry source) => IsOpeningStudy
        ? Task.CompletedTask
        : send(ReaderEvents.OpenStudy(chapter.BookId, chapter.ChapterNumber, source));

    private void Draw()
    {
        if (_state is not { } state || _texts is not { } texts) return;
        var strings = texts.Strings;
        var isVertical = state.Settings.IsVerticalReadingEnabled;
        Style.Update(state.Settings);
        Version = state.VersionAbbreviation ?? "";
        VersionName = Version == ""
            ? strings.Get("read_change_bible_version")
            : $"{strings.Get("read_change_bible_version")}, {Version}";
        IsRead = state.IsChapterRead;
        ReadText = strings.Get(state.IsChapterRead ? "read_status_read" : "read_mark_as_read");
        HasReadButton = !isVertical && state.Content == ReaderContent.Loaded;
        Previous = NameOf(state.Previous, texts);
        Next = NameOf(state.Next, texts);
        HasLinks = !isVertical && state.Content == ReaderContent.Loaded;
        IsLoadingPrevious = state.IsLoadingPreviousChapter;
        IsLoadingNext = state.IsLoadingNextChapter;
        IsOpeningStudy = state.IsOpeningStudy;
        CompletedDay = state.CompletedDay;
        DrawChapters(state, texts);
        DrawError(state, texts);
        IsLoading = state.Content == ReaderContent.Loading;
        IsLoaded = state.Content == ReaderContent.Loaded;
        // The chapters added are gone with it, so their neighbors can be asked for again.
        if (!CanGrow) (_startReachedAt, _endReachedAt) = (null, null);
        var opened = new ChapterLinkState(state.BookId, state.ChapterNumber);
        var shown = Shown();
        Title = shown?.Title ?? NameOf(opened, texts);
        StudyName = (shown ?? Chapters.FirstOrDefault(chapter => chapter.Chapter == opened))?.StudyName
            ?? strings.Get("read_chapter_study_card_title");
    }

    private void DrawChapters(ReaderState state, AppTexts texts)
    {
        Chapters.Match(
            [.. state.Chapters.Select(chapter => new ChapterLinkState(chapter.BookId, chapter.ChapterNumber))],
            chapter => chapter.Chapter,
            chapter => new ReaderChapterModel(chapter, Style));
        for (var i = 0; i < state.Chapters.Count; i++)
        {
            Chapters[i].Update(state.Chapters[i], state.Settings, state.IsOpeningStudy, texts);
        }
    }

    private void DrawError(ReaderState state, AppTexts texts)
    {
        var strings = texts.Strings;
        var missing = state.MissingChapter;
        Connection = missing is { Problem: { } problem } ? ConnectionOf(problem, missing, strings) : null;
        // The problem's own page says it all.
        if (Connection is not null) missing = null;
        IsMissing = missing is not null;
        Error = missing switch
        {
            null => state.Content == ReaderContent.Failed && Connection is null ? strings.Get("read_unknown_error_occurred") : "",
            // A first run without a connection doesn't know the versions yet.
            { VersionName: "" } => strings.Get("windows_versions_not_loaded"),
            { IsStalled: true } => strings.Get("windows_version_download_stopped", missing.VersionName),
            { Download.Status: Versions.DownloadStatus.Paused } => strings.Get("windows_version_download_paused", missing.VersionName),
            { Download.Status: Versions.DownloadStatus.Downloading } => strings.Get("windows_version_downloading", missing.VersionName),
            _ => strings.Get(
                "read_chapter_not_downloaded_error",
                texts.BookName(state.BookId),
                state.ChapterNumber,
                missing.VersionName),
        };
        DownloadStatus = missing is null or { IsStalled: true } ? "" : DownloadTexts.Progress(missing.Download, missing.SizeInBytes, strings);
        DownloadProgress = (missing?.Download.Progress ?? 0) * 100;
        DownloadText = missing switch
        {
            null => "",
            { VersionName: "" } or { IsStalled: true } => strings.Get("windows_try_again"),
            { Download.Status: Versions.DownloadStatus.Downloading } => "",
            { Download.Status: Versions.DownloadStatus.Paused } => strings.Get("read_resume_download"),
            { SizeInBytes: { } size } => strings.Get("read_download_version_with_size", DownloadTexts.Size(size, strings)),
            _ => strings.Get("read_download_version"),
        };
    }

    private static ConnectionFailure ConnectionOf(ChapterProblemState problem, MissingChapterState missing, AppStrings strings) =>
        problem.Cause is { } cause
            ? ConnectionFailure.Of(
                cause,
                strings.Get("read_chapter_subject"),
                strings,
                message: cause == ConnectionCause.Server ? strings.Get("connection_server_chapter_message") : null,
                retriesByItself: missing.IsResumedWhenFixed,
                canReadDownloaded: missing.CanReadDownloaded)
            : ConnectionFailure.Storage(strings, missing.CanReadDownloaded);

    private static string NameOf(ChapterLinkState? chapter, AppTexts texts) => chapter is null
        ? ""
        : $"{texts.BookName(chapter.BookId)} {chapter.ChapterNumber}";
}
