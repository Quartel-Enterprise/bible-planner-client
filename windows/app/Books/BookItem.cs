using BiblePlanner.Client.Books;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Documents;
using Microsoft.UI.Xaml.Media;

namespace BiblePlanner.App.Books;

/// <summary>What the templates of a book take from its model.</summary>
public sealed class BookItem
{
    private static readonly Brush NoBackground = new SolidColorBrush(Microsoft.UI.Colors.Transparent);

    private BookItem()
    {
    }

    /// <summary>Marks the part of a name the search matched, in the app's color.</summary>
    public static readonly DependencyProperty MatchProperty = DependencyProperty.RegisterAttached(
        "Match",
        typeof(object),
        typeof(BookItem),
        new PropertyMetadata(null, (sender, change) => Mark((TextBlock)sender, change.NewValue)));

    public static object GetMatch(DependencyObject element) => element.GetValue(MatchProperty);

    public static void SetMatch(DependencyObject element, object value) => element.SetValue(MatchProperty, value);

    /// <summary>The color of the mark, which the template takes from the theme on screen.</summary>
    public static readonly DependencyProperty MarkBrushProperty = DependencyProperty.RegisterAttached(
        "MarkBrush",
        typeof(Brush),
        typeof(BookItem),
        new PropertyMetadata(null, (sender, _) => Mark((TextBlock)sender, GetMatch(sender))));

    public static Brush? GetMarkBrush(DependencyObject element) => (Brush?)element.GetValue(MarkBrushProperty);

    public static void SetMarkBrush(DependencyObject element, Brush? value) => element.SetValue(MarkBrushProperty, value);

    public static object Boxed(NameMatch match) => match;

    /// <summary>A check on a finished book.</summary>
    public static string StatusGlyph(bool isCompleted) => isCompleted ? "\uE73E" : "\uE82D";

    public static Visibility WhenList(BookLayout layout) => Visible.When(layout == BookLayout.List);

    public static Visibility WhenGrid(BookLayout layout) => Visible.When(layout != BookLayout.List);

    /// <summary>The book a cover draws, none while the book has no cover, so a hidden one lets its files go.</summary>
    public static string CoverOf(string id, bool hasCover) => hasCover ? id : "";

    /// <summary>Over a cover, the heart stands inside its corner.</summary>
    public static Thickness HeartMargin(bool hasCover) => new(hasCover ? 16 : 4);

    /// <summary>The narrowest a card gets, which decides how many fit side by side.</summary>
    public static double CardWidth(BookLayout layout) => layout switch
    {
        BookLayout.GridDense => 116,
        BookLayout.GridMedium => 156,
        _ => 210,
    };

    private static void Mark(TextBlock text, object? value)
    {
        text.TextHighlighters.Clear();
        if (value is not NameMatch { Length: > 0 } match || GetMarkBrush(text) is not { } brush) return;
        text.TextHighlighters.Add(new TextHighlighter
        {
            Background = NoBackground,
            Foreground = brush,
            Ranges = { new TextRange { StartIndex = match.Start, Length = match.Length } },
        });
    }
}
