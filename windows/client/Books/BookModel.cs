using BiblePlanner.Client.App;

namespace BiblePlanner.Client.Books;

public sealed class BookModel(string id) : Observable
{
    private string _name = "";
    private NameMatch _match;
    private string _chapters = "";
    private string _percentage = "";
    private double _progress;
    private bool _isCompleted;
    private bool _isFavorite;
    private bool _hasCover;
    private double _coverShare;
    private bool _isCoverChecked;
    private bool _isFinaleVisible;
    private string _openName = "";
    private string _favoriteName = "";

    public string Id { get; } = id;
    public string Name { get => _name; private set => Set(ref _name, value); }

    /// <summary>The part of the name the search matched.</summary>
    public NameMatch Match { get => _match; private set => Set(ref _match, value); }

    /// <summary>The chapters read, like "3 / 50"; empty where the card has no room for them.</summary>
    public string Chapters { get => _chapters; private set => Set(ref _chapters, value); }

    public string Percentage { get => _percentage; private set => Set(ref _percentage, value); }

    /// <summary>From 0 to 100.</summary>
    public double Progress { get => _progress; private set => Set(ref _progress, value); }

    public bool IsCompleted { get => _isCompleted; private set => Set(ref _isCompleted, value); }
    public bool IsFavorite { get => _isFavorite; private set => Set(ref _isFavorite, value); }

    /// <summary>Whether a cover takes the place of the book's icon.</summary>
    public bool HasCover { get => _hasCover; private set => Set(ref _hasCover, value); }

    /// <summary>How much of the cover has its colors, from 0 to 1.</summary>
    public double CoverShare { get => _coverShare; private set => Set(ref _coverShare, value); }

    public bool IsCoverChecked { get => _isCoverChecked; private set => Set(ref _isCoverChecked, value); }

    /// <summary>Whether the cover may show what its finale brought.</summary>
    public bool IsFinaleVisible { get => _isFinaleVisible; private set => Set(ref _isFinaleVisible, value); }

    /// <summary>What a screen reader says for the item that opens the book.</summary>
    public string OpenName { get => _openName; private set => Set(ref _openName, value); }

    /// <summary>What a screen reader says for its favorite button.</summary>
    public string FavoriteName { get => _favoriteName; private set => Set(ref _favoriteName, value); }

    internal void Update(BookState book, string highlightQuery, BookLayout layout, AppTexts texts)
    {
        Name = book.Name;
        Match = NameMatch.Find(book.Name, highlightQuery);
        Chapters = layout == BookLayout.GridDense ? "" : book.ChapterProgressText;
        Percentage = book.PercentageText;
        Progress = book.Progress * 100;
        IsCompleted = book.IsCompleted;
        IsFavorite = book.IsFavorite;
        HasCover = book.Cover is not null;
        CoverShare = book.Cover?.ReadShare ?? 0;
        IsCoverChecked = book.Cover is { IsCheckVisible: true };
        IsFinaleVisible = book.Cover is { IsFinaleVisible: true };
        OpenName = $"{book.Name}, {book.ChapterProgressText}, {book.PercentageText}";
        FavoriteName = $"{texts.Strings.Get("books_favorite")}, {book.Name}";
    }
}
