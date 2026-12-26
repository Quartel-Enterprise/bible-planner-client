using BiblePlanner.Client.App;
using BiblePlanner.Client.ReadingPlan;

namespace BiblePlanner.Client.Days;

public sealed class PassageModel(int index) : Observable
{
    private string _title = "";
    private string _verses = "";
    private string _name = "";
    private bool _isRead;

    public int Index { get; } = index;
    public string Title { get => _title; private set => Set(ref _title, value); }

    /// <summary>The verses of a partial chapter, empty for a whole chapter or book.</summary>
    public string Verses { get => _verses; private set => Set(ref _verses, value); }

    /// <summary>What a screen reader says for the passage.</summary>
    public string Name { get => _name; private set => Set(ref _name, value); }

    public bool IsRead { get => _isRead; private set => Set(ref _isRead, value); }

    internal void Update(PassageRowState row, AppTexts texts)
    {
        var book = texts.BookName(row.BookId);
        Title = row.ChapterNumber is { } chapter ? $"{book} {chapter}" : book;
        Verses = row is { StartVerse: { } start, EndVerse: { } end }
            ? $"{texts.Strings.Get("day_verses")} {start}–{end}"
            : "";
        Name = Verses == "" ? Title : $"{Title}, {Verses}";
        IsRead = row.IsRead;
    }
}
