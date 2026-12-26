using BiblePlanner.App.Reader;
using BiblePlanner.Client.Chat;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Documents;

namespace BiblePlanner.App.Chat;

/// <summary>Writes a message, with what it quotes from Scripture in the reader's font.</summary>
public sealed class ChatText
{
    public static readonly DependencyProperty SegmentsProperty = DependencyProperty.RegisterAttached(
        "Segments",
        typeof(object),
        typeof(ChatText),
        new PropertyMetadata(null, (sender, change) => Write((TextBlock)sender, change.NewValue as IReadOnlyList<ChatSegment>)));

    private ChatText()
    {
    }

    public static object? GetSegments(DependencyObject element) => element.GetValue(SegmentsProperty);

    public static void SetSegments(DependencyObject element, object? value) => element.SetValue(SegmentsProperty, value);

    public static object Boxed(IReadOnlyList<ChatSegment> segments) => segments;

    private static void Write(TextBlock block, IReadOnlyList<ChatSegment>? segments)
    {
        block.Inlines.Clear();
        foreach (var segment in segments ?? [])
        {
            var run = new Run { Text = segment.Text };
            if (segment.IsQuote) run.FontFamily = ReaderFonts.Title;
            block.Inlines.Add(run);
        }
    }
}
