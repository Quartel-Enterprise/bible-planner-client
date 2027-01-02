using System.Diagnostics;
using System.Runtime.InteropServices;
using BiblePlanner.App.Verses;
using BiblePlanner.Client.Reader;
using Microsoft.UI.Input;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Input;
using Microsoft.UI.Xaml.Media;
using Windows.Foundation;
using Windows.System;

namespace BiblePlanner.App.Reader;

// The selection: a click takes a verse (with Ctrl one more, with Shift up to it), a double click a word, and a drag a
// phrase, which the shared code decides on.
public sealed partial class ReaderPage
{
    private const double PanelBesideWidth = 900;
    private const double PanelWidth = 340;
    private const double PanelHeightShare = 0.5;
    // How far the mouse goes before a press is a drag.
    private const double DragDistance = 6;

    private static readonly TimeSpan DoubleClickTime = TimeSpan.FromMilliseconds(GetDoubleClickTime());
    private readonly DispatcherTimer _placement = new();
    private FrameworkElement? _panel;
    private Press? _press;
    private Tap? _tap;
    private bool _hasDragged;
    // What the page was last pressed with, for the click of a number, which doesn't say. Null for the keyboard.
    private PointerDeviceType? _pressedWith;

    private void WatchPresses()
    {
        AddHandler(
            PointerPressedEvent,
            new PointerEventHandler((_, e) => _pressedWith = e.Pointer.PointerDeviceType),
            handledEventsToo: true);
        PreviewKeyDown += (_, _) => _pressedWith = null;
    }

    private static VersePick? PickOf(PointerDeviceType? device) => ReaderPageModel.PickOf(
        // A pen holds no keys either.
        isTouch: device is PointerDeviceType.Touch or PointerDeviceType.Pen,
        isControlHeld: TextFocus.IsHeld(VirtualKey.Control),
        isShiftHeld: TextFocus.IsHeld(VirtualKey.Shift));

    /// <summary>What stands beside the text, or null for nothing.</summary>
    public void ShowPanel(FrameworkElement? panel)
    {
        _panel = panel;
        PlacePanel();
    }

    public static string NoteGlyph(NoteIcon icon) => icon == NoteIcon.Handwritten ? "\uED63" : "\uE70B";

    private async void OnAnnotationsClick(object sender, RoutedEventArgs e)
    {
        // The verses selected here would stay selected under another chapter opened from the list.
        if (_panel is VersePanel panel) await panel.Model.CloseAsync();
        await Model.OpenAnnotationsAsync();
    }

    private void PlacePanel()
    {
        _placement.Stop();
        // It moves the text from under the mouse that is choosing a phrase, which places it once it ends.
        if (_press?.IsDragging == true) return;
        // Or that may be about to click again: a double click has to land on the same word, and never on the panel.
        if (_tap is { } tap && DoubleClickTime - Stopwatch.GetElapsedTime(tap.Time) is { Ticks: > 0 } wait)
        {
            _placement.Interval = wait;
            _placement.Start();
            return;
        }
        var place = FindPlace();
        var isBeside = ActualWidth >= PanelBesideWidth;
        PanelHost.Child = _panel;
        PanelHost.Visibility = Visible.With(_panel);
        PanelHost.Width = isBeside ? PanelWidth : double.NaN;
        PanelHost.MaxHeight = isBeside ? double.PositiveInfinity : Math.Max(ActualHeight * PanelHeightShare, 0);
        Grid.SetRow(PanelHost, isBeside ? 1 : 2);
        Grid.SetColumn(PanelHost, isBeside ? 1 : 0);
        Grid.SetColumnSpan(PanelHost, isBeside ? 1 : 2);
        // The text gets narrower beside it, and what was being read stays in place.
        if (place is not null) KeepPlace(place);
    }

    private (ReaderChapterModel Chapter, WordPosition Position)? FindWord(RichTextBlock block, Point point)
    {
        if (block.Tag is not VerseModel verse) return null;
        var offset = VerseInk.OffsetAt(block, point);
        // Over its number, which selects the verse by itself.
        return offset < 0 ? null : (verse.Chapter, new WordPosition(verse.Number, offset));
    }

    private async void OnVerseTapped(object sender, TappedRoutedEventArgs e)
    {
        // The end of a drag, which already chose its phrase.
        if (_hasDragged) return;
        var block = (RichTextBlock)sender;
        // A click on the number is no word, so a double click there never takes the word of an older click.
        _tap = null;
        if (FindWord(block, e.GetPosition(block)) is not var (chapter, position)) return;
        _tap = new Tap(chapter, position, Stopwatch.GetTimestamp());
        await Model.ClickWordAsync(chapter, position, PickOf(e.PointerDeviceType));
    }

    // On the word of the first click, wherever the text went meanwhile.
    private async void OnVerseDoubleTapped(object sender, DoubleTappedRoutedEventArgs e)
    {
        if (_hasDragged || _tap is not { } tap) return;
        _tap = null;
        await Model.HoldWordAsync(tap.Chapter, tap.Position);
        PlacePanel();
    }

    private void OnVerseLoaded(object sender, RoutedEventArgs e)
    {
        var block = (RichTextBlock)sender;
        // Once: it may enter the window again with what is set here still on it.
        block.Loaded -= OnVerseLoaded;
        VerseInk.DrawNumber(block);
        if (block.Tag is not VerseModel verse || VerseInk.NumberOf(block) is not { } number) return;
        void ShowName() => AutomationProperties.SetName(number, verse.Name);
        ShowName();
        verse.PropertyChanged += (_, change) =>
        {
            if (change.PropertyName == nameof(verse.Name)) ShowName();
        };
        number.Click += async (_, _) =>
        {
            var pick = PickOf(_pressedWith);
            // Spent: a click no press came before (Narrator's, say) is no finger's.
            _pressedWith = null;
            await Model.ClickVerseAsync(verse.Chapter, verse.Number, pick);
        };
    }

    private async void OnNoteClick(object sender, RoutedEventArgs e)
    {
        if (sender is Button { Tag: VerseModel verse }) await Model.OpenNoteAsync(verse.Chapter, verse);
    }

    // A mouse or a pen hovers over a verse before it takes it; a finger only touches it, so its lift leaves the mark of
    // a mouse still over the verse.
    private void OnVerseRowPointerEntered(object sender, PointerRoutedEventArgs e)
    {
        if (e.Pointer.PointerDeviceType != PointerDeviceType.Touch) ShowHover(sender, isShown: true);
    }

    private void OnVerseRowPointerExited(object sender, PointerRoutedEventArgs e)
    {
        if (e.Pointer.PointerDeviceType != PointerDeviceType.Touch) ShowHover(sender, isShown: false);
    }

    // A pen that scrolls the text loses the row without leaving it, while it still touches the screen. One that lifts
    // from the note or the number in the row loses its capture too, and is still over the row.
    private void OnVerseRowPointerCaptureLost(object sender, PointerRoutedEventArgs e)
    {
        if (e.Pointer.IsInContact) OnVerseRowPointerCanceled(sender, e);
    }

    private void OnVerseRowPointerCanceled(object sender, PointerRoutedEventArgs e)
    {
        if (e.Pointer.PointerDeviceType == PointerDeviceType.Pen) ShowHover(sender, isShown: false);
    }

    private static void ShowHover(object row, bool isShown)
    {
        var mark = ((Grid)row).Children.OfType<Border>().First(border => border.Tag is "Hover");
        mark.Opacity = isShown ? 1 : 0;
    }

    private void OnVersePointerPressed(object sender, PointerRoutedEventArgs e)
    {
        _hasDragged = false;
        var block = (RichTextBlock)sender;
        // A finger scrolls the text instead.
        if (e.Pointer.PointerDeviceType != PointerDeviceType.Mouse) return;
        var point = e.GetCurrentPoint(block);
        if (!point.Properties.IsLeftButtonPressed) return;
        _press = FindWord(block, point.Position) is var (chapter, position)
            ? new Press(chapter, position, e.GetCurrentPoint(this).Position)
            : null;
    }

    private async void OnVersePointerMoved(object sender, PointerRoutedEventArgs e)
    {
        if (_press is not { } press) return;
        // Released where nothing said so.
        if (!e.GetCurrentPoint(this).Properties.IsLeftButtonPressed)
        {
            EndPress();
            return;
        }
        var block = (RichTextBlock)sender;
        var point = e.GetCurrentPoint(this).Position;
        if (!press.IsDragging)
        {
            if (Math.Abs(point.X - press.Point.X) + Math.Abs(point.Y - press.Point.Y) < DragDistance) return;
            // So the mouse is followed over the other verses too.
            if (!block.CapturePointer(e.Pointer)) return;
            press.IsDragging = _hasDragged = true;
        }
        if (FindBlockAt(e.GetCurrentPoint(null).Position) is not { } target) return;
        // A phrase stays in its chapter.
        if (FindWord(target, e.GetCurrentPoint(target).Position) is not var (chapter, end) || chapter != press.Chapter) return;
        if (end == press.End) return;
        press.End = end;
        await Model.DragPhraseAsync(chapter, press.Start, end);
    }

    private void OnVersePointerEnded(object sender, PointerRoutedEventArgs e)
    {
        var wasDragging = _press?.IsDragging == true;
        EndPress();
        if (wasDragging) ((RichTextBlock)sender).ReleasePointerCapture(e.Pointer);
    }

    private void EndPress()
    {
        var wasDragging = _press?.IsDragging == true;
        _press = null;
        if (wasDragging) PlacePanel();
    }

    private RichTextBlock? FindBlockAt(Point point) => VisualTreeHelper
        .FindElementsInHostCoordinates(point, ChapterList)
        .OfType<RichTextBlock>()
        .FirstOrDefault(block => block.Tag is VerseModel);

    [DllImport("user32.dll")]
    private static extern uint GetDoubleClickTime();

    /// <param name="Time">When, as Stopwatch counts.</param>
    private sealed record Tap(ReaderChapterModel Chapter, WordPosition Position, long Time);

    private sealed class Press(ReaderChapterModel chapter, WordPosition start, Point point)
    {
        public ReaderChapterModel Chapter { get; } = chapter;
        public WordPosition Start { get; } = start;
        public Point Point { get; } = point;
        public WordPosition? End { get; set; }
        public bool IsDragging { get; set; }
    }
}
