using System.Collections.ObjectModel;
using BiblePlanner.Client.App;

namespace BiblePlanner.Client.Books;

/// <summary>A book: draws nothing, only turns the shared state into what the page binds to.</summary>
public sealed class BookPageModel(Func<object, Task> send) : Observable
{
    private LoadedBookDetailsState? _state;
    private AppTexts? _texts;
    private readonly LeaveOnce _leave = new(send, BookDetailsEvents.Back, TimeProvider.System);
    private bool _isLoaded;
    private bool _isFavorite;
    private bool _isSynopsisExpanded;
    private double _progress;
    private string _title = "";
    private string _group = "";
    private string _readCount = "";
    private string _percentage = "";
    private string _synopsis = "";
    private string _synopsisToggleText = "";
    private string _toggleAllText = "";
    private string _coverBook = "";
    private BookCoverState? _cover;
    private bool _movesCover;
    private string _coverCount = "";
    private IReadOnlyList<CoverPassagePart> _coverPassages = [];

    /// <summary>The question before the whole book goes back to unread opened, with its message, or closed (null).</summary>
    public event Action<string?>? UnmarkQuestionChanged;

    public ObservableCollection<ChapterModel> Chapters { get; } = [];
    public bool IsLoaded { get => _isLoaded; private set => Set(ref _isLoaded, value); }
    public bool IsFavorite { get => _isFavorite; private set => Set(ref _isFavorite, value); }
    public bool IsSynopsisExpanded { get => _isSynopsisExpanded; private set => Set(ref _isSynopsisExpanded, value); }

    /// <summary>From 0 to 100.</summary>
    public double Progress { get => _progress; private set => Set(ref _progress, value); }

    public string Title { get => _title; private set => Set(ref _title, value); }
    public string Group { get => _group; private set => Set(ref _group, value); }
    public string ReadCount { get => _readCount; private set => Set(ref _readCount, value); }
    public string Percentage { get => _percentage; private set => Set(ref _percentage, value); }
    public string Synopsis { get => _synopsis; private set => Set(ref _synopsis, value); }
    public string SynopsisToggleText { get => _synopsisToggleText; private set => Set(ref _synopsisToggleText, value); }
    public string ToggleAllText { get => _toggleAllText; private set => Set(ref _toggleAllText, value); }

    /// <summary>Whose cover to read, empty while there is none to show.</summary>
    public string CoverBook { get => _coverBook; private set => Set(ref _coverBook, value); }

    /// <summary>What the cover shows. Null while the covers are off, and the page looks as it does without them.</summary>
    public BookCoverState? Cover { get => _cover; private set => Set(ref _cover, value); }

    public bool MovesCover { get => _movesCover; private set => Set(ref _movesCover, value); }

    /// <summary>The chapters read as the page says it beside the cover, like "2 of 4 read".</summary>
    public string CoverCount { get => _coverCount; private set => Set(ref _coverCount, value); }

    /// <summary>The line under the cover, empty for no line.</summary>
    public IReadOnlyList<CoverPassagePart> CoverPassages
    {
        get => _coverPassages;
        // The same line drawn again would take the keyboard away from its links.
        private set
        {
            if (!value.SequenceEqual(_coverPassages)) Set(ref _coverPassages, value);
        }
    }

    public void UpdateTexts(AppTexts texts)
    {
        _texts = texts;
        Draw();
    }

    public void Update(BookDetailsState state)
    {
        var wasAsking = _state?.IsConfirmingUnmarkAll == true;
        _state = state.Loaded;
        Draw();
        var isAsking = _state?.IsConfirmingUnmarkAll == true;
        if (isAsking != wasAsking) UnmarkQuestionChanged?.Invoke(isAsking ? UnmarkQuestion() : null);
    }

    public Task ToggleFavoriteAsync() => send(BookDetailsEvents.ToggleFavorite);

    public Task ToggleSynopsisAsync() => send(BookDetailsEvents.ToggleSynopsis);

    public Task ToggleAllChaptersAsync() => send(BookDetailsEvents.ToggleAllChapters);

    public Task ConfirmUnmarkAllAsync() => send(BookDetailsEvents.ConfirmUnmarkAll);

    public Task DismissUnmarkAllAsync() => send(BookDetailsEvents.DismissUnmarkAll);

    public Task OpenChapterAsync(ChapterModel chapter) => send(BookDetailsEvents.OpenChapter(chapter.Number));

    public Task OpenCoverPassageAsync(string reference) => send(BookDetailsEvents.OpenCoverPassage(reference));

    public Task GoBackAsync() => _leave.LeaveAsync();

    private string UnmarkQuestion() => _state is { } book && _texts is { } texts
        ? texts.Strings.GetPlural("book_details_unmark_all_message", book.Chapters.Count, texts.BookName(book.BookId))
        : "";

    private static IReadOnlyList<CoverPassagePart> PassagesOf(LoadedBookDetailsState book, AppTexts texts)
    {
        // The texts go up to three, more than any cover has.
        var references = book.CoverPassages.Take(3).ToArray();
        if (references.Length == 0) return [];
        var names = references.Select(reference => $"{texts.BookName(book.BookId)} {reference}").ToArray();
        // Only the first one says the book.
        return
        [
            .. texts.Strings
                .GetPieces($"windows_cover_passages_{references.Length}", [names[0], .. references[1..]])
                .Select(piece => piece.Argument is { } index
                    ? new CoverPassagePart(piece.Text, references[index], names[index])
                    : new CoverPassagePart(piece.Text)),
        ];
    }

    private void Draw()
    {
        if (_state is { } book && _texts is { } texts)
        {
            var strings = texts.Strings;
            Title = texts.BookName(book.BookId);
            Group = texts.BookGroupTitle(book.GroupKey);
            ReadCount = $"{book.ReadChaptersCount}/{book.Chapters.Count} {strings.Get("book_details_read_count_suffix")}";
            // As the book's own item in the list writes it.
            Percentage = $"{book.ReadPercentage}%";
            Progress = book.Progress * 100;
            IsFavorite = book.IsFavorite;
            Synopsis = book.Synopsis;
            IsSynopsisExpanded = book.IsSynopsisExpanded;
            SynopsisToggleText = strings.Get(
                book.IsSynopsisExpanded ? "book_details_show_less" : "book_details_show_more");
            ToggleAllText = strings.Get(
                book.AreAllChaptersRead ? "book_details_mark_all_as_unread" : "book_details_mark_all_as_read");
            Chapters.Match(
                [.. book.Chapters.Select(chapter => chapter.Number)],
                chapter => chapter.Number,
                number => new ChapterModel(number));
            Cover = book.Cover;
            CoverBook = book.Cover is null ? "" : book.BookId;
            MovesCover = book.AreCoverAnimationsEnabled;
            CoverCount = strings.GetPluralOf(
                "windows_cover_read_count",
                book.Chapters.Count,
                book.ReadChaptersCount,
                book.Chapters.Count);
            CoverPassages = PassagesOf(book, texts);
            for (var i = 0; i < book.Chapters.Count; i++) Chapters[i].Update(book.Chapters[i], texts);
        }
        IsLoaded = _state is not null && _texts is not null;
    }
}
