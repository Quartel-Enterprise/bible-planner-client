using BiblePlanner.Client.Books;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;

namespace BiblePlanner.App.Books;

/// <summary>The cover of a book of the list, with a small check once it is finished.</summary>
public sealed partial class BookCover : UserControl
{
    public static readonly DependencyProperty BookProperty = DependencyProperty.Register(
        nameof(Book),
        typeof(BookModel),
        typeof(BookCover),
        new PropertyMetadata(null));

    public BookCover() => InitializeComponent();

    public BookModel? Book { get => (BookModel?)GetValue(BookProperty); set => SetValue(BookProperty, value); }
}
