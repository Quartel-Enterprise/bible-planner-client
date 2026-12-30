using BiblePlanner.App.Completion;
using BiblePlanner.Client.App;
using BiblePlanner.Client.Listening;
using BiblePlanner.Client.Reader;
using Microsoft.UI.Input;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Input;
using Microsoft.UI.Xaml.Media;
using Windows.Foundation;
using Windows.System;
using Windows.UI.Core;

namespace BiblePlanner.App.Reader;

/// <summary>A chapter of the Bible, or several while reading vertically, with what acts on it over the text.</summary>
public sealed partial class ReaderPage : UserControl, IRoutePage
{
    // How near an end of the text gets before the chapter past it is asked for.
    private const double EdgeDistance = 800;
    // How far down the window the chapter being read may start.
    private const double VisibleChapterOffset = 120;
    private static readonly TimeSpan FlashTime = TimeSpan.FromSeconds(2);

    // Past the ruler's handle.
    private const double RulerSide = 40;
    private const double WideBarWidth = 640;
    private readonly Thickness _padding;
    private readonly Thickness _barPadding;
    private readonly double _barSpacing;
    private readonly DispatcherTimer _flash = new() { Interval = FlashTime };
    private IReadOnlyList<VerseModel> _flashing = [];
    private bool _isFocusShown;
    // Where the text is on its way to.
    private double? _target;
    // The text goes along with the voice, unless the person went elsewhere in it.
    private bool _isFollowingVoice = true;
    // A scroll still on its way, which the voice must not pull back from: where it ends says whether to follow.
    private bool _isScrolling;
    // The text just came, and the keys that scroll it only reach what has the focus.
    private bool _wantsFocus;
    private bool _hasFocused;

    public ReaderPage(Func<object, Task> send, Func<object, Task> sendListening, AppTexts texts)
    {
        Model = new ReaderPageModel(send);
        Listening = new ReaderListeningModel(Model, sendListening);
        InitializeComponent();
        // Before anything adds to it.
        _padding = Column.Padding;
        (_barPadding, _barSpacing) = (Bar.Padding, Bar.ColumnSpacing);
        ApplyTexts(texts);
        ApplyStyle();
        ApplyReadButton();
        Model.Style.PropertyChanged += (_, change) =>
        {
            // One of the three that another size changes is enough.
            if (change.PropertyName is nameof(ReaderStyle.LineHeight) or nameof(ReaderStyle.Font) or nameof(ReaderStyle.Ruler)) ApplyStyle();
        };
        Model.PropertyChanged += (_, change) =>
        {
            if (change.PropertyName == nameof(Model.IsRead)) ApplyReadButton();
            if (change.PropertyName == nameof(Model.ReadText)) ShowReadTip();
            if (change.PropertyName == nameof(Model.IsLoaded))
            {
                ApplyStyle();
                // One that comes under another page only takes it the first time: the page gives back what had it.
                _wantsFocus = Model.IsLoaded && (Visibility == Visibility.Visible || !_hasFocused);
                DispatcherQueue.TryEnqueue(FocusText);
            }
            // Which chapter the button is for.
            if (change.PropertyName == nameof(Model.Title)) Listening.Refresh();
        };
        Listening.PropertyChanged += (_, change) =>
        {
            // The next chapter listened to is followed again, as on the other apps.
            if (change.PropertyName == nameof(Listening.IsListening) && !Listening.IsListening) _isFollowingVoice = true;
            if (change.PropertyName == nameof(Listening.Verse)) FollowVoice();
        };
        // Covered by another page it has nothing to draw and no place to scroll to, and the voice goes on.
        RegisterPropertyChangedCallback(VisibilityProperty, (_, _) =>
        {
            Listening.Show(Visibility == Visibility.Visible);
            DispatcherQueue.TryEnqueue(FollowVoice);
            DispatcherQueue.TryEnqueue(FocusText);
        });
        GotFocus += (_, _) =>
        {
            if (_wantsFocus) DispatcherQueue.TryEnqueue(FocusText);
            ShowTextFocus();
        };
        LostFocus += (_, _) => ShowTextFocus();
        _placement.Tick += (_, _) => PlacePanel();
        SizeChanged += (_, size) =>
        {
            FitBar(size.NewSize.Width >= WideBarWidth);
            var wasBeside = size.PreviousSize.Width >= PanelBesideWidth;
            if (_panel is not null && (wasBeside != size.NewSize.Width >= PanelBesideWidth || !wasBeside)) PlacePanel();
        };
        _flash.Tick += (_, _) => EndFlash();
        BottomStack.SizeChanged += (_, size) =>
        {
            Ruler.Lift(size.NewSize.Height);
            PadText();
        };
        Ruler.ReserveChanged += PadText;
        Scroller.SizeChanged += (_, _) => PadText();
        Ruler.Stepped += async delta => await Model.StepRulerAsync(delta);
        Ruler.Closed += async () => await Model.DismissRulerAsync();
        // A finger scrolls the text with the same move, so only a mouse leads the ruler; also over what handles it.
        Scroller.AddHandler(
            PointerMovedEvent,
            new PointerEventHandler((_, e) =>
            {
                // Nor one that is choosing a phrase or holding the scroll bar.
                if (e.Pointer.PointerDeviceType != PointerDeviceType.Mouse || e.Pointer.IsInContact) return;
                Ruler.Follow(e.GetCurrentPoint(Scroller).Position.Y);
            }),
            handledEventsToo: true);
    }

    public ReaderPageModel Model { get; }

    public ReaderListeningModel Listening { get; }

    /// <summary>What the appearance menu opens from.</summary>
    public FrameworkElement AppearanceAnchor => AppearanceButton;

    public void ApplyTexts(AppTexts texts)
    {
        var strings = texts.Strings;
        AutomationProperties.SetName(LoadingRing, strings.Get("windows_loading"));
        var appearance = strings.Get("read_reader_appearance");
        AutomationProperties.SetName(AppearanceButton, appearance);
        ToolTipService.SetToolTip(AppearanceButton, appearance);
        var study = strings.Get("read_chapter_study_card_title");
        AutomationProperties.SetName(StudyButton, study);
        ToolTipService.SetToolTip(StudyButton, study);
        var annotations = strings.Get("annotations_title");
        AutomationProperties.SetName(AnnotationsButton, annotations);
        ToolTipService.SetToolTip(AnnotationsButton, annotations);
        ManageButton.Content = strings.Get("read_manage_bible_versions");
        RetryButton.Content = strings.Get("read_retry");
        PreviousLabel.Text = strings.Get("read_previous_chapter");
        NextLabel.Text = strings.Get("read_next_chapter");
        FinishedReadButton.Content = strings.Get("read_mark_as_read");
        var dismiss = strings.Get("read_listening_dismiss");
        AutomationProperties.SetName(FinishedDismissButton, dismiss);
        ToolTipService.SetToolTip(FinishedDismissButton, dismiss);
        Ruler.ApplyTexts(strings);
        Model.UpdateTexts(texts);
        Listening.UpdateTexts(texts);
        (BannerHost.Content as CompletionBanner)?.ApplyTexts(texts);
        AutomationProperties.SetName(PreviousButton, $"{PreviousLabel.Text}, {Model.Previous}");
        AutomationProperties.SetName(NextButton, $"{NextLabel.Text}, {Model.Next}");
    }

    public void Update(ReaderState state)
    {
        // A chapter added over the text, or another size of it, must not move what is being read.
        var place = FindPlace();
        Model.Update(state);
        AutomationProperties.SetName(PreviousButton, $"{PreviousLabel.Text}, {Model.Previous}");
        AutomationProperties.SetName(NextButton, $"{NextLabel.Text}, {Model.Next}");
        if (!Model.IsLoaded) return;
        if (place is not null) KeepPlace(place);
        ShowFocus();
        // The verses may be others now, with none of them marked.
        Listening.Refresh();
        // A short text has its ends in view with no scroll to say so.
        DispatcherQueue.TryEnqueue(Follow);
    }

    public double BannerHeight => BottomStack.ActualHeight;

    /// <summary>Suggests something under the text, or nothing anymore.</summary>
    public void ShowBanner(CompletionBanner? banner) => BannerHost.Content = banner;

    public void Leave() => EndFlash();

    public Task GoBackAsync() => Model.GoBackAsync();

    private void ApplyStyle()
    {
        ChapterList.FontSize = Model.Style.FontSize;
        ChapterList.FontFamily = ReaderFonts.Of(Model.Style.Font);
        // Over a text only: there is nothing to light while it loads.
        Ruler.Show(Model.IsLoaded ? Model.Style.Ruler : null, Model.Style);
        PadText();
    }

    // What stands over the end of the text makes it longer, so the links past it can still be reached, and the ruler's
    // handle makes it start further in where the window has no room beside it.
    private void PadText()
    {
        var hasHandle = Ruler.Visibility == Visibility.Visible;
        var side = hasHandle && Scroller.ActualWidth < Column.MaxWidth + _padding.Left ? RulerSide : _padding.Left;
        Column.Padding = new Thickness(
            side,
            _padding.Top,
            side,
            _padding.Bottom + BottomStack.ActualHeight + Ruler.Reserve);
    }

    // The title keeps its place in a narrow window: the read button gives up its words, which the end of the text has too.
    private void FitBar(bool isWide)
    {
        // The title stays in line with the text.
        Bar.Padding = isWide ? _barPadding : new Thickness(_barPadding.Left, _barPadding.Top, 12, _barPadding.Bottom);
        Bar.ColumnSpacing = isWide ? _barSpacing : 4;
        ReadLabel.Visibility = BiblePlanner.App.Visible.When(isWide);
        ShowReadTip();
    }

    // Only while the button doesn't say it already.
    private void ShowReadTip() =>
        ToolTipService.SetToolTip(ReadButton, ReadLabel.Visibility == Visibility.Visible ? null : Model.ReadText);

    private void ApplyReadButton() => ReadButton.Style = (Style)Application.Current.Resources[
        Model.IsRead ? "DefaultButtonStyle" : "AccentButtonStyle"];

    // Again once the page has a size: a text that loads under another page has no verse to scroll to yet.
    private void OnSizeChanged(object sender, SizeChangedEventArgs e)
    {
        if (e.PreviousSize.Height > 0) return;
        ShowFocus();
        FollowVoice();
        DispatcherQueue.TryEnqueue(Follow);
        DispatcherQueue.TryEnqueue(FocusText);
    }

    private void FocusText()
    {
        if (!_wantsFocus || XamlRoot is null) return;
        if (Visibility != Visibility.Visible || Scroller.ViewportHeight <= 0) return;
        // A dialog or a menu over the text keeps it, and the text asks again once the page has it back.
        if (VisualTreeHelper.GetOpenPopupsForXamlRoot(XamlRoot).Any(popup => popup.Child is not ToolTip)) return;
        _wantsFocus = false;
        _hasFocused = true;
        // Set once, since the title goes on to the next chapters as they are scrolled to, and would be said aloud each time.
        AutomationProperties.SetName(Scroller, Model.Title);
        Scroller.Focus(FocusState.Programmatic);
    }

    // Only for who uses the keyboard: after a click it would draw a line over every chapter.
    private void ShowTextFocus() =>
        TextFocusLine.Visibility = BiblePlanner.App.Visible.When(Scroller.FocusState == FocusState.Keyboard);

    // The space bar goes a page on, as in a browser, but presses the button or the number in focus.
    private void OnTextKeyDown(object sender, KeyRoutedEventArgs e)
    {
        if (e.Key != VirtualKey.Space || !ReferenceEquals(e.OriginalSource, Scroller)) return;
        // Alt with it opens the window's menu, and Ctrl with it is another shortcut.
        if (e.KeyStatus.IsMenuKeyDown || IsHeld(VirtualKey.Control)) return;
        e.Handled = true;
        var isBack = IsHeld(VirtualKey.Shift);
        // Less what stands over the end of the text, and a line to go on from.
        var page = Math.Max(
            Model.Style.LineHeight,
            Scroller.ViewportHeight - BottomStack.ActualHeight - Ruler.Reserve - Model.Style.LineHeight);
        Scroller.ChangeView(null, Math.Clamp(Offset + (isBack ? -page : page), 0, Scroller.ScrollableHeight), null);
    }

    private static bool IsHeld(VirtualKey key) =>
        InputKeyboardSource.GetKeyStateForCurrentThread(key).HasFlag(CoreVirtualKeyStates.Down);

    // Only once the verse is out of a comfortable part of the window, so the text doesn't move with each one.
    private void FollowVoice()
    {
        if (Listening.Verse is { } verse && _isFollowingVoice && !_isScrolling && Model.Focus is null
            && Visibility == Visibility.Visible && Scroller.ViewportHeight > 0
            && !IsInView(verse, bottomMargin: Scroller.ViewportHeight / 4))
        {
            Scroller.UpdateLayout();
            if (TopOf(verse) is { } top) ScrollTo(top - VisibleChapterOffset);
        }
        ShowBackToVerse();
    }

    private void ShowBackToVerse() => BackToVerseButton.Visibility =
        BiblePlanner.App.Visible.When(!_isFollowingVoice && Listening.Verse is not null);

    /// <param name="bottomMargin">How much of the end of the window doesn't count.</param>
    private bool IsInView(VerseModel verse, double bottomMargin = 0)
    {
        if (Find(ChapterList, verse) is not { } element) return false;
        // From the element found, without looking for it in the whole text again.
        var top = element.TransformToVisual(Column).TransformPoint(new Point(0, 0)).Y;
        var bottom = Offset + Scroller.ViewportHeight - bottomMargin;
        // One taller than the window is in view with any part of it.
        return top < bottom && top + element.ActualHeight > Offset
            && (top + element.ActualHeight <= bottom || bottomMargin == 0 || top <= Offset + VisibleChapterOffset);
    }

    private void ShowFocus()
    {
        if (Model.Focus is not { } focus)
        {
            _isFocusShown = false;
            return;
        }
        if (_isFocusShown || Scroller.ViewportHeight <= 0) return;
        Scroller.UpdateLayout();
        var chapter = Model.Chapters.FirstOrDefault(chapter =>
            chapter.Chapter == new ChapterLinkState(focus.BookId, focus.ChapterNumber));
        VerseModel[] verses = [.. chapter?.Verses.Where(verse => focus.VerseNumbers.Contains(verse.Number)) ?? []];
        if (verses.Length > 0)
        {
            if (TopOf(verses[0]) is not { } top) return;
            ScrollTo(top - VisibleChapterOffset);
            EndFlash();
            _flashing = verses;
            ReaderPageModel.Flash(_flashing, isFlashing: true);
            _flash.Start();
        }
        // Told once, whatever arrives before the shared code answers. A verse this version leaves out has nothing to show.
        _isFocusShown = true;
        _ = Model.FinishFocusAsync();
    }

    private void EndFlash()
    {
        _flash.Stop();
        ReaderPageModel.Flash(_flashing, isFlashing: false);
        _flashing = [];
    }

    private double Offset => _target ?? Scroller.VerticalOffset;

    private void ScrollTo(double offset)
    {
        var target = Math.Clamp(offset, 0, Scroller.ScrollableHeight);
        // It moves later, and until then the offset still says where the text was.
        if (Scroller.ChangeView(null, target, null, disableAnimation: true)) _target = target;
    }

    /// <summary>What is at the top of the window: a verse, or a chapter whose title is still in view.</summary>
    private Place? FindPlace()
    {
        if (!Model.IsLoaded || Scroller.ViewportHeight <= 0) return null;
        var chapter = Model.Chapters.LastOrDefault(chapter => TopOf(chapter) <= Offset);
        if (chapter is null || Find(ChapterList, chapter) is not { } element) return null;
        Place place = new(chapter.Chapter, null, TopOf(chapter) - Offset ?? 0);
        foreach (var verse in VersesIn(element))
        {
            var top = verse.TransformToVisual(Column).TransformPoint(new Point(0, 0)).Y - Offset;
            if (top > 0) break;
            place = place with { VerseNumber = ((VerseModel)verse.Tag).Number, Distance = top };
        }
        return place;
    }

    private void KeepPlace(Place place)
    {
        Scroller.UpdateLayout();
        var chapter = Model.Chapters.FirstOrDefault(chapter => chapter.Chapter == place.Chapter);
        // Another version may leave the verse out.
        object? target = chapter?.Verses.FirstOrDefault(verse => verse.Number == place.VerseNumber);
        if ((target ?? chapter) is not { } model || TopOf(model) is not { } top) return;
        var offset = top - place.Distance;
        if (Math.Abs(offset - Offset) > 1) ScrollTo(offset);
    }

    private static IEnumerable<FrameworkElement> VersesIn(DependencyObject parent)
    {
        for (var i = 0; i < VisualTreeHelper.GetChildrenCount(parent); i++)
        {
            var child = VisualTreeHelper.GetChild(parent, i);
            if (child is StackPanel { Tag: VerseModel } verse)
            {
                yield return verse;
                continue;
            }
            foreach (var inner in VersesIn(child)) yield return inner;
        }
    }

    /// <summary>Where a chapter or a verse starts in the whole text.</summary>
    private double? TopOf(object model) =>
        Find(ChapterList, model)?.TransformToVisual(Column).TransformPoint(new Point(0, 0)).Y;

    private static FrameworkElement? Find(DependencyObject parent, object model)
    {
        for (var i = 0; i < VisualTreeHelper.GetChildrenCount(parent); i++)
        {
            var child = VisualTreeHelper.GetChild(parent, i);
            if (child is StackPanel { Tag: { } tag } element)
            {
                if (tag == model) return element;
                // Neither another verse nor another chapter holds it, unless that chapter has the verse: each scroll asks.
                if (tag is VerseModel) continue;
                if (tag is ReaderChapterModel chapter && !(model is VerseModel verse && chapter.Verses.Contains(verse))) continue;
            }
            if (Find(child, model) is { } found) return found;
        }
        return null;
    }

    private void OnViewChanged(object? sender, ScrollViewerViewChangedEventArgs e)
    {
        _target = null;
        _isScrolling = e.IsIntermediate;
        Follow();
        if (e.IsIntermediate || Listening.Verse is not { } verse) return;
        _isFollowingVoice = IsInView(verse);
        ShowBackToVerse();
    }

    private async void Follow()
    {
        if (!Model.IsLoaded || Scroller.ViewportHeight <= 0) return;
        var offset = Offset;
        var shown = Model.Chapters.LastOrDefault(chapter => TopOf(chapter) <= offset + VisibleChapterOffset)
                    ?? Model.Chapters.FirstOrDefault();
        if (shown is not null) await Model.ShowChapterAsync(shown);
        if (Scroller.ScrollableHeight - offset < EdgeDistance) await Model.ReachEndAsync();
        if (offset < EdgeDistance) await Model.ReachStartAsync();
    }

    private async void OnReadClick(object sender, RoutedEventArgs e) => await Model.ToggleReadAsync();

    private async void OnChapterReadClick(object sender, RoutedEventArgs e)
    {
        if (sender is Button { Tag: ReaderChapterModel chapter }) await Model.ToggleReadAsync(chapter);
    }

    private async void OnListenClick(object sender, RoutedEventArgs e)
    {
        _isFollowingVoice = true;
        await Listening.ListenAsync();
    }

    private void OnBackToVerseClick(object sender, RoutedEventArgs e)
    {
        _isFollowingVoice = true;
        FollowVoice();
    }

    private async void OnFinishedReadClick(object sender, RoutedEventArgs e) => await Listening.MarkFinishedAsReadAsync();

    private async void OnFinishedDismissClick(object sender, RoutedEventArgs e) => await Listening.DismissFinishedAsync();

    private async void OnStudyClick(object sender, RoutedEventArgs e) => await Model.OpenStudyAsync();

    private async void OnChapterStudyClick(object sender, RoutedEventArgs e)
    {
        if (sender is Button { Tag: ReaderChapterModel chapter }) await Model.OpenStudyAsync(chapter);
    }

    private async void OnVersionClick(object sender, RoutedEventArgs e) => await Model.OpenVersionsAsync();

    private async void OnAppearanceClick(object sender, RoutedEventArgs e) => await Model.OpenAppearanceAsync();

    private async void OnDownloadClick(object sender, RoutedEventArgs e) => await Model.DownloadAsync();

    private async void OnRetryClick(object sender, RoutedEventArgs e) => await Model.RetryAsync();

    private async void OnPreviousClick(object sender, RoutedEventArgs e) => await Model.OpenPreviousAsync();

    private async void OnNextClick(object sender, RoutedEventArgs e) => await Model.OpenNextAsync();

    /// <param name="VerseNumber">Null at the chapter's title.</param>
    /// <param name="Distance">How far its start is from the top of the window.</param>
    private sealed record Place(ChapterLinkState Chapter, int? VerseNumber, double Distance);
}
