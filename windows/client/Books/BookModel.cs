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
        OpenName = $"{book.Name}, {book.ChapterProgressText}, {book.PercentageText}";
        FavoriteName = $"{texts.Strings.Get("books_favorite")}, {book.Name}";
    }
}
