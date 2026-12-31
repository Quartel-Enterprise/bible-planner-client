using BiblePlanner.App.Covers;
using BiblePlanner.Client.Books;
using BiblePlanner.Client.Covers;
using Microsoft.UI.Composition;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Documents;
using Microsoft.UI.Xaml.Hosting;
using Microsoft.UI.Xaml.Media;
using Windows.Foundation;

namespace BiblePlanner.App.Books;

/// <summary>
/// The wide cover at the top of the page, once there is one: from edge to edge on a narrow page, folding into a bar as it
/// scrolls, and a card beside the book's name on a wide one. Without it the page has its plain head.
/// </summary>
public sealed partial class BookPage
{
    // Between the cover from edge to edge and the text, and between the lines under a cover.
    private const double Gap = 16;
    private const double LineGap = 8;
    private const double CardRounding = 24;

    private readonly CoverFold _fold;
    private readonly ScalarTransition _nameTransition = new();
    private bool _hasCover;
    private bool _isNameInBar;

    public CoverStage Covers { get; }

    private bool IsWide => ActualWidth >= CoverHeader.WideFrom;

    private void ConnectCover()
    {
        // It is moved past the top of the page, over what is above it.
        var overlay = ElementCompositionPreview.GetElementVisual(Overlay);
        overlay.Clip = overlay.Compositor.CreateInsetClip();
        Scroller.Loaded += (_, _) => PutOverContent();
        WideCover.AvailabilityChanged += () =>
        {
            ShowCover();
            FollowCover();
        };
        WideCover.FinaleEnded += async () => await Model.EndFinaleAsync();
        SizeChanged += (_, _) => PlaceCover();
        foreach (var measured in new FrameworkElement[] { Bar, LongestWord, CardFavorite }) measured.SizeChanged += (_, _) => PlaceCover();
        Model.PropertyChanged += (_, change) =>
        {
            switch (change.PropertyName)
            {
                case nameof(Model.Cover):
                    ShowCover();
                    break;
                case nameof(Model.MovesCover):
                    Covers.CanMove = Model.MovesCover;
                    break;
                case nameof(Model.IsFinalePlaying):
                    FollowFinale();
                    // Not for a cover that can't be drawn, which plays nothing.
                    if (Model.IsFinalePlaying && WideCover.IsAvailable != false) GoToTop();
                    FollowCover();
                    break;
                case nameof(Model.CoverPassages):
                    WritePassages();
                    break;
                case nameof(Model.Title):
                    LongestWord.Text = Model.Title.Replace(' ', '\n');
                    break;
            }
        };
    }

    // Inside the scroller the bar takes the wheel and the keys for it, and nothing hides its scroll bar.
    private void PutOverContent()
    {
        if (Overlay.Parent != Scroller.Parent) return;
        Scroller.ApplyTemplate();
        DependencyObject content = Scroller;
        while (content is not ScrollContentPresenter) content = VisualTreeHelper.GetChild(content, 0);
        var parts = (Grid)VisualTreeHelper.GetParent(content);
        ((Panel)Overlay.Parent).Children.Remove(Overlay);
        Grid.SetRowSpan(Overlay, Grid.GetRowSpan((FrameworkElement)content));
        Grid.SetColumnSpan(Overlay, Grid.GetColumnSpan((FrameworkElement)content));
        parts.Children.Insert(parts.Children.IndexOf((UIElement)content) + 1, Overlay);
    }

    private void ShowCover()
    {
        var hasCover = Model.Cover is not null && WideCover.IsAvailable == true;
        // Not before the finale was seen, or it would say that there is one.
        ReplayButton.Visibility = Visible.When(hasCover && Model.Cover is { IsFinaleVisible: true });
        if (hasCover == _hasCover) return;
        _hasCover = hasCover;
        var height = Body.ActualHeight;
        CoverPlace.Opacity = hasCover ? 1 : 0;
        CoverHead.Visibility = Visible.When(hasCover);
        PlainHead.Visibility = Visible.WhenNot(hasCover);
        PlaceCover();
        if (Scroller.VerticalOffset == 0) return;
        if (Model.IsFinalePlaying)
        {
            GoToTop();
            return;
        }
        // It may come after the person scrolled, and what they are reading stays where it is.
        Scroller.UpdateLayout();
        Scroller.ChangeView(null, Scroller.VerticalOffset + Body.ActualHeight - height, null, disableAnimation: true);
    }

    private void PlaceCover()
    {
        if (ActualWidth == 0) return;
        Bar.Visibility = Visible.When(_hasCover && !IsWide);
        CardFavorite.Visibility = CardRoom.Visibility = Visible.When(IsWide);
        if (IsWide) PlaceCard();
        else SpreadCover();
        (ReplayButton.Width, ReplayButton.Height, ReplayButton.Margin) = (CoverPlace.Width, CoverPlace.Height, CoverPlace.Margin);
        ReplayOutline.CornerRadius = new CornerRadius(WideCover.Rounding);
        FollowScroll();
    }

    private void SpreadCover()
    {
        (CoverPlace.Width, CoverPlace.Height) = (ActualWidth, CoverHeader.FullHeight(ActualWidth));
        CoverPlace.Margin = new Thickness(0);
        WideCover.Rounding = 0;
        BarGround.Height = Bar.ActualHeight;
        var margin = CoverHeader.Margin;
        Body.Padding = _hasCover ? new Thickness(margin, CoverPlace.Height + Gap, margin, margin) : new Thickness(margin);
        PlaceFacts(isBeside: false);
        _fold.Spread(ActualWidth, Bar.ActualHeight, Bar.Padding.Left + Bar.ColumnDefinitions[0].ActualWidth + Bar.ColumnSpacing);
    }

    private void PlaceCard()
    {
        var content = Math.Min(ActualWidth, Body.MaxWidth);
        var width = CoverHeader.CardWidth(content);
        (CoverPlace.Width, CoverPlace.Height) = (width, CoverHeader.CardHeight(width));
        (CardRoom.Width, CardRoom.Height) = (CoverPlace.Width, CoverPlace.Height);
        CoverPlace.Margin = new Thickness((ActualWidth - content) / 2 + CoverHeader.Margin, CoverHeader.Margin, 0, 0);
        WideCover.Rounding = CardRounding;
        Body.Padding = new Thickness(CoverHeader.Margin);
        var room = content - 2 * CoverHeader.Margin - width - CoverHead.ColumnSpacing;
        var needed = LongestWord.ActualWidth + 12 + CardFavorite.ActualWidth;
        // Only with large text.
        PlaceFacts(isBeside: needed <= room);
        _fold.Ride();
    }

    private void PlaceFacts(bool isBeside)
    {
        Grid.SetRow(CoverFacts, isBeside ? 0 : 2);
        Grid.SetColumn(CoverFacts, isBeside ? 1 : 0);
        Grid.SetColumnSpan(CoverFacts, isBeside ? 1 : 2);
        var isUnderSomething = !isBeside && (IsWide || Model.CoverPassages.Count > 0);
        CoverFacts.Margin = new Thickness(0, isUnderSomething ? LineGap : 0, 0, 0);
        Passages.Margin = new Thickness(0, IsWide ? LineGap : 0, 0, 0);
    }

    private void FollowScroll()
    {
        var offset = Scroller.VerticalOffset;
        _fold.Follow(offset, Covers.Moves);
        WideCover.IsPaused = _fold.IsFolded;
        WideCover.DistanceFromView = IsWide ? offset - CoverHeader.Margin - CoverPlace.Height : 0;
        BarGround.IsHitTestVisible = _fold.IsFolded;
        // Until then it is just where the cover shows, which is cut from above as the page goes up under the bar.
        ReplayButton.IsHitTestVisible = !_fold.IsFolded;
        FollowFinale();
        var isNameInBar = _hasCover && !IsWide && CoverTitle.TransformToVisual(this).TransformPoint(new Point(0, CoverTitle.ActualHeight)).Y < Bar.ActualHeight;
        if (isNameInBar == _isNameInBar) return;
        _isNameInBar = isNameInBar;
        BarName.OpacityTransition = Covers.Moves ? _nameTransition : null;
        BarName.Opacity = isNameInBar ? 1 : 0;
    }

    // From the top of the page, where the whole cover is. Once it plays, the person may scroll as they like.
    private void FollowFinale() =>
        WideCover.IsFinalePlaying = Model.IsFinalePlaying && (WideCover.IsFinalePlaying || Scroller.VerticalOffset == 0);

    private async void FollowCover() => await Model.FollowCoverAsync(WideCover.HasFailed);

    private void GoToTop() => Scroller.ChangeView(null, 0, null, disableAnimation: !Covers.Moves);

    private void WritePassages()
    {
        Passages.Inlines.Clear();
        foreach (var part in Model.CoverPassages)
        {
            var run = new Run { Text = part.Text };
            Passages.Inlines.Add(part.Reference is { } reference ? LinkTo(reference, part.Name, run) : run);
        }
        Passages.Visibility = Visible.WithItems(Model.CoverPassages.Count);
        PlaceCover();
    }

    private Hyperlink LinkTo(string reference, string name, Run run)
    {
        var link = new Hyperlink { Inlines = { run } };
        AutomationProperties.SetName(link, name);
        link.Click += async (_, _) => await Model.OpenCoverPassageAsync(reference);
        return link;
    }

    private async void OnReplayClick(object sender, RoutedEventArgs e) => await Model.ReplayFinaleAsync();

    private void OnReplayFocusChanged(object sender, RoutedEventArgs e) =>
        ReplayOutline.Visibility = Visible.When(ReplayButton.FocusState == FocusState.Keyboard);

    private void OnScrolled(object sender, ScrollViewerViewChangedEventArgs e) => FollowScroll();

    // What gets the focus would stop under the bar.
    private void OnBringIntoView(UIElement sender, BringIntoViewRequestedEventArgs args)
    {
        var bar = Bar.ActualHeight;
        var target = args.TargetRect;
        if (Bar.Visibility == Visibility.Visible) args.TargetRect = new Rect(target.X, target.Y - bar, target.Width, target.Height + bar);
    }

    // Always in view, and the page would scroll to show what is at its top.
    private void OnBringOverlayIntoView(UIElement sender, BringIntoViewRequestedEventArgs args) => args.Handled = true;

    private async void OnBackClick(object sender, RoutedEventArgs e) => await GoBackAsync();
}
