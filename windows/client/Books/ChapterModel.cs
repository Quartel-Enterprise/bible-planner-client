using BiblePlanner.Client.App;

namespace BiblePlanner.Client.Books;

public sealed class ChapterModel(int number) : Observable
{
    private bool _isRead;
    private string _name = "";

    public int Number { get; } = number;
    public bool IsRead { get => _isRead; private set => Set(ref _isRead, value); }

    /// <summary>What a screen reader says for the chapter.</summary>
    public string Name { get => _name; private set => Set(ref _name, value); }

    internal void Update(ChapterState chapter, AppTexts texts)
    {
        IsRead = chapter.IsRead;
        Name = $"{Number}, {texts.Strings.Get(IsRead ? "book_details_chapter_read" : "book_details_chapter_unread")}";
    }
}
