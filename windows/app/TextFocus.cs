using BiblePlanner.App.Studies;
using Microsoft.UI.Input;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Input;
using Microsoft.UI.Xaml.Media;
using Windows.System;
using Windows.UI.Core;

namespace BiblePlanner.App;

/// <summary>
/// Gives a page's text the focus as it comes, or the keys that scroll it would go to the page's first button. A line at its
/// top says it has the keyboard, instead of an outline around all of it.
/// </summary>
internal sealed class TextFocus
{
    // What one page of the text leaves in sight, to go on from.
    private const double DefaultLine = 24;

    private readonly UserControl _page;
    private readonly ScrollViewer _text;
    private readonly Border _line;
    private readonly Func<string> _nameOf;
    private bool _isWanted;

    /// <param name="page">What the text is in.</param>
    /// <param name="text">What scrolls.</param>
    /// <param name="line">Over the text's top, with TextFocusLineStyle.</param>
    /// <param name="nameOf">What a screen reader calls the text.</param>
    public TextFocus(UserControl page, ScrollViewer text, Border line, Func<string> nameOf)
    {
        (_page, _text, _line, _nameOf) = (page, text, line, nameOf);
        Offset = () => text.VerticalOffset;
        text.UseSystemFocusVisuals = false;
        text.KeyDown += OnKeyDown;
        // A text that comes under another page has no size until that one goes.
        text.SizeChanged += (_, size) =>
        {
            if (size.PreviousSize.Height <= 0) TakeSoon();
        };
        page.RegisterPropertyChangedCallback(UIElement.VisibilityProperty, (_, _) => TakeSoon());
        page.GotFocus += (_, _) =>
        {
            TakeSoon();
            ShowLine();
        };
        page.LostFocus += (_, _) => ShowLine();
    }

    /// <summary>Whether the text ever had it.</summary>
    public bool HasTaken { get; private set; }

    /// <summary>How much of the text's end something else stands over.</summary>
    public Func<double> Covered { get; init; } = () => 0;

    /// <summary>Where the text is, or where a scroll still on its way takes it.</summary>
    public Func<double> Offset { get; init; }

    /// <summary>How tall a line of the text is.</summary>
    public Func<double> LineHeight { get; init; } = () => DefaultLine;

    /// <summary>The text came: it takes the focus once it can be seen.</summary>
    public void Want(bool isWanted = true)
    {
        _isWanted = isWanted;
        TakeSoon();
    }

    /// <summary>For a text that may come again as it is read, and must not take it from what the person went to.</summary>
    public void WantOnce()
    {
        if (!HasTaken) Want();
    }

    /// <summary>What had the focus is gone, and the text takes it back. False while there is none to read.</summary>
    public bool TakeBack()
    {
        if (!HasTaken || _text.Visibility != Visibility.Visible) return false;
        Want();
        return true;
    }

    /// <summary>The app changed language with the page open. Not for the reader, whose title follows the scroll.</summary>
    public void Rename()
    {
        if (HasTaken) AutomationProperties.SetName(_text, _nameOf());
    }

    private void TakeSoon()
    {
        if (_isWanted) _page.DispatcherQueue.TryEnqueue(Take);
    }

    private void Take()
    {
        if (!_isWanted || _page.XamlRoot is null) return;
        if (_page.Visibility != Visibility.Visible || _text.ViewportHeight <= 0) return;
        // A dialog or a menu over the text keeps it, and the text asks again once the page has it back.
        if (VisualTreeHelper.GetOpenPopupsForXamlRoot(_page.XamlRoot).Any(popup => popup.Child is not ToolTip)) return;
        _isWanted = false;
        HasTaken = true;
        // Set only here: the reader's title goes on to the next chapters as they are scrolled to, and each would be said aloud.
        AutomationProperties.SetName(_text, _nameOf());
        // Not before: a text that never comes would be a stop with no name and nothing to scroll.
        _text.IsTabStop = true;
        _text.Focus(FocusState.Programmatic);
    }

    // Only for who uses the keyboard: after a click it would draw a line over every text.
    private void ShowLine() => _line.Visibility = Visible.When(_text.FocusState == FocusState.Keyboard);

    // The space bar goes a page on, as in a browser, but presses the button or the link in focus.
    private void OnKeyDown(object sender, KeyRoutedEventArgs e)
    {
        if (e.Key != VirtualKey.Space || !ReferenceEquals(e.OriginalSource, _text)) return;
        // Alt with it opens the window's menu, and Ctrl with it is another shortcut.
        if (e.KeyStatus.IsMenuKeyDown || IsHeld(VirtualKey.Control)) return;
        e.Handled = true;
        var page = Math.Max(LineHeight(), _text.ViewportHeight - Covered() - NoticePlace.RoomIn(_text) - LineHeight());
        var top = Offset() + (IsHeld(VirtualKey.Shift) ? -page : page);
        _text.ChangeView(null, Math.Clamp(top, 0, _text.ScrollableHeight), null);
    }

    private static bool IsHeld(VirtualKey key) =>
        InputKeyboardSource.GetKeyStateForCurrentThread(key).HasFlag(CoreVirtualKeyStates.Down);
}
