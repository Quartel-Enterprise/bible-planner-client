using System.Collections.ObjectModel;
using BiblePlanner.Client.App;

namespace BiblePlanner.Client.Books;

/// <summary>A book: draws nothing, only turns the shared state into what the page binds to.</summary>
public sealed class BookPageModel(Func<object, Task> send) : Observable
{
    private LoadedBookDetailsState? _state;
    private AppTexts? _texts;
    private bool _isLeaving;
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

    public async Task GoBackAsync()
    {
        // The page leaves once the shared code answers, and a second back meanwhile would leave the screen below too.
        if (_isLeaving) return;
        _isLeaving = true;
        try
        {
            await send(BookDetailsEvents.Back);
        }
        catch
        {
            // A back that never reached the shared code mustn't leave the page without one.
            _isLeaving = false;
            throw;
        }
    }

    private string UnmarkQuestion() => _state is { } book && _texts is { } texts
        ? texts.Strings.GetPlural("book_details_unmark_all_message", book.Chapters.Count, texts.BookName(book.BookId))
        : "";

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
            for (var i = 0; i < book.Chapters.Count; i++) Chapters[i].Update(book.Chapters[i], texts);
        }
        IsLoaded = _state is not null && _texts is not null;
    }
}
