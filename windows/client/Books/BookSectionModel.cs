using System.Collections.ObjectModel;
using BiblePlanner.Client.App;

namespace BiblePlanner.Client.Books;

/// <summary>A titled part of the books: a group, or the books a search or filter found.</summary>
public sealed class BookSectionModel(string key) : Observable
{
    private string _title = "";
    private BookLayout _layout;

    public string Key { get; } = key;
    public ObservableCollection<BookModel> Books { get; } = [];
    public string Title { get => _title; private set => Set(ref _title, value); }
    public BookLayout Layout { get => _layout; private set => Set(ref _layout, value); }

    internal void Update(string title, IReadOnlyList<BookState> books, LoadedBooksState state, AppTexts texts)
    {
        Title = title;
        Layout = state.Layout;
        Books.Match([.. books.Select(book => book.Id)], book => book.Id, id => new BookModel(id));
        for (var i = 0; i < books.Count; i++) Books[i].Update(books[i], state.HighlightQuery, state.Layout, texts);
    }
}
