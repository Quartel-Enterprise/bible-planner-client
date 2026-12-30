using BiblePlanner.Client.Reader;
using BiblePlanner.Client.Verses;
using Microsoft.UI.Text;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Documents;
using Microsoft.UI.Xaml.Media;
using Windows.Foundation;
using Windows.UI;
using Windows.UI.Text;

namespace BiblePlanner.App.Reader;

/// <summary>Draws the highlights and the selection on a verse, and finds the letter under a point.</summary>
public sealed class VerseInk
{
    private const double PhraseOpacity = 0.35;

    public static readonly DependencyProperty MarksProperty = DependencyProperty.RegisterAttached(
        "Marks",
        typeof(object),
        typeof(VerseInk),
        new PropertyMetadata(null, (sender, _) => Draw((RichTextBlock)sender)));

    /// <summary>The colors the template takes from the theme on screen.</summary>
    public static readonly DependencyProperty TextBrushProperty = DependencyProperty.RegisterAttached(
        "TextBrush",
        typeof(Brush),
        typeof(VerseInk),
        new PropertyMetadata(null, (sender, _) => Draw((RichTextBlock)sender)));

    public static readonly DependencyProperty PhraseBrushProperty = DependencyProperty.RegisterAttached(
        "PhraseBrush",
        typeof(Brush),
        typeof(VerseInk),
        new PropertyMetadata(null, (sender, _) => Draw((RichTextBlock)sender)));

    /// <summary>The text over a solid <see cref="PhraseBrushProperty"/>, which the word a voice reads has.</summary>
    public static readonly DependencyProperty SpokenTextBrushProperty = DependencyProperty.RegisterAttached(
        "SpokenTextBrush",
        typeof(Brush),
        typeof(VerseInk),
        new PropertyMetadata(null, (sender, _) => Draw((RichTextBlock)sender)));

    /// <summary>
    /// The color of the verse's number, which can't take it from the theme by itself: a link in a text isn't an element, so it
    /// would follow Windows' theme and not the app's.
    /// </summary>
    public static readonly DependencyProperty NumberBrushProperty = DependencyProperty.RegisterAttached(
        "NumberBrush",
        typeof(Brush),
        typeof(VerseInk),
        new PropertyMetadata(null, (sender, _) => DrawNumber((RichTextBlock)sender)));

    private VerseInk()
    {
    }

    public static object? GetMarks(DependencyObject element) => element.GetValue(MarksProperty);

    public static void SetMarks(DependencyObject element, object? value) => element.SetValue(MarksProperty, value);

    public static Brush? GetSpokenTextBrush(DependencyObject element) => (Brush?)element.GetValue(SpokenTextBrushProperty);

    public static void SetSpokenTextBrush(DependencyObject element, Brush? value) => element.SetValue(SpokenTextBrushProperty, value);

    public static Brush? GetTextBrush(DependencyObject element) => (Brush?)element.GetValue(TextBrushProperty);

    public static void SetTextBrush(DependencyObject element, Brush? value) => element.SetValue(TextBrushProperty, value);

    public static Brush? GetPhraseBrush(DependencyObject element) => (Brush?)element.GetValue(PhraseBrushProperty);

    public static void SetPhraseBrush(DependencyObject element, Brush? value) => element.SetValue(PhraseBrushProperty, value);

    public static Brush? GetNumberBrush(DependencyObject element) => (Brush?)element.GetValue(NumberBrushProperty);

    public static void SetNumberBrush(DependencyObject element, Brush? value) => element.SetValue(NumberBrushProperty, value);

    public static object Boxed(VerseMarks marks) => marks;

    public static SolidColorBrush BrushOf(HighlightColor color, double opacity = 1) =>
        new(Color.FromArgb(AlphaOf(opacity), color.Red, color.Green, color.Blue));

    /// <summary>The place in the verse's text nearest to a point of the block; negative over its number.</summary>
    public static int OffsetAt(RichTextBlock block, Point point)
    {
        if (TextOf(block) is not { } text || block.GetPositionFromPoint(point) is not { } position) return -1;
        return Math.Min(position.Offset - text.ContentStart.Offset, text.Text.Length);
    }

    /// <summary>The link the verse's number is.</summary>
    public static Hyperlink? NumberOf(RichTextBlock block) =>
        (block.Blocks.FirstOrDefault() as Paragraph)?.Inlines.OfType<Hyperlink>().FirstOrDefault();

    private static Run? TextOf(RichTextBlock block) =>
        (block.Blocks.FirstOrDefault() as Paragraph)?.Inlines.LastOrDefault() as Run;

    /// <summary>Also for a block that just loaded, whose color came before its text.</summary>
    public static void DrawNumber(RichTextBlock block)
    {
        if (NumberOf(block) is not { } number) return;
        if (GetNumberBrush(block) is { } brush) number.Foreground = brush;
        else number.ClearValue(TextElement.ForegroundProperty);
    }

    private static void Draw(RichTextBlock block)
    {
        block.TextHighlighters.Clear();
        if (GetMarks(block) is not VerseMarks marks || GetTextBrush(block) is not { } textBrush) return;
        if (TextOf(block) is not { } text) return;
        text.TextDecorations = marks.IsSelected ? TextDecorations.Underline : TextDecorations.None;
        if (marks.Ranges.Count == 0 && marks.Phrase is null && marks.SpokenWord is null) return;
        // The highlighters count from the block's start, which has the verse's number and a space before its text.
        var start = ((Paragraph)block.Blocks[0]).Inlines.Where(inline => inline != text).Sum(LengthOf);
        void Paint(int from, int to, Brush background, Brush? foreground = null) => block.TextHighlighters.Add(new TextHighlighter
        {
            Background = background,
            Foreground = foreground ?? textBrush,
            Ranges = { new TextRange { StartIndex = start + from, Length = to - from } },
        });
        foreach (var range in marks.Ranges) Paint(range.Start, range.End, BrushOf(range.Color, range.Color.Opacity));
        if (GetPhraseBrush(block) is not SolidColorBrush phraseBrush) return;
        if (marks.Phrase is { } phrase)
        {
            var color = phraseBrush.Color;
            color.A = AlphaOf(PhraseOpacity);
            Paint(phrase.Start, phrase.End, new SolidColorBrush(color));
        }
        // Solid, so it stands out from a phrase selected in the same verse.
        if (marks.SpokenWord is { } word) Paint(word.Start, word.End, phraseBrush, GetSpokenTextBrush(block));
    }

    // In the color itself: a highlighter ignores the opacity of its brush.
    private static byte AlphaOf(double opacity) => (byte)Math.Round(opacity * 255);

    private static int LengthOf(Inline inline) => inline switch
    {
        Run run => run.Text.Length,
        Span span => span.Inlines.Sum(LengthOf),
        _ => 0,
    };
}
