using BiblePlanner.App.Covers;
using BiblePlanner.App.Dialogs;
using BiblePlanner.Client.App;
using BiblePlanner.Client.Books;
using BiblePlanner.Client.Bridge;
using BiblePlanner.Client.Covers;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Automation.Peers;
using Microsoft.UI.Xaml.Controls;

namespace BiblePlanner.App.Books;

/// <summary>Says a book was finished, while its cover takes its last colors and plays its finale.</summary>
public sealed partial class BookFinaleDialog : RouteDialog
{
    private const double WidestCover = 400;
    private const double CoverRounding = 12;

    private readonly BookFinaleModel _model;
    private readonly CoverView _cover = new() { Kind = CoverKind.BOOK_HEADER, Rounding = CoverRounding };
    private readonly Viewbox _check = new()
    {
        Width = 34,
        Height = 34,
        Margin = new Thickness(14),
        HorizontalAlignment = HorizontalAlignment.Right,
        VerticalAlignment = VerticalAlignment.Bottom,
        IsHitTestVisible = false,
        Child = new ContentControl { Style = (Style)Application.Current.Resources["CoverCheckStyle"] },
    };
    private readonly Button _replay = new()
    {
        HorizontalAlignment = HorizontalAlignment.Stretch,
        VerticalAlignment = VerticalAlignment.Stretch,
        CornerRadius = new CornerRadius(CoverRounding),
        Style = (Style)Application.Current.Resources["RowButtonStyle"],
    };
    private readonly TextBlock _passages = new()
    {
        Style = (Style)Application.Current.Resources["SecondaryTextStyle"],
        TextWrapping = TextWrapping.Wrap,
    };
    private readonly CoverFrame _frame;

    public BookFinaleDialog(AppTexts texts, BridgeClient bridge, Func<object, Task> send)
    {
        _model = new BookFinaleModel(texts, send);
        PrimaryButtonText = texts.Strings.Get("windows_book_finale_continue");
        CloseButtonText = texts.Strings.Get("sheet_close");
        DefaultButton = ContentDialogButton.Primary;
        Labels.Set(_replay, texts.Strings.Get("windows_cover_replay"));
        // Its last passage only joins at the end.
        AutomationProperties.SetLiveSetting(_passages, AutomationLiveSetting.Polite);
        _frame = new CoverFrame
        {
            MaxWidth = WidestCover,
            // Cut as the page's card is, or the smallest window would leave the passages under what there is to scroll.
            MaxHeight = CoverHeader.CardHeight(WidestCover),
            Children = { _cover, _check, _replay },
            Covers = { Bridge = bridge },
        };
        Content = new ScrollViewer { Content = new StackPanel { Spacing = 12, Children = { _frame, _passages } } };
        // It is there from the start where nothing moves, and Continue is what the dialog is for.
        PassFirstFocusOver(_replay);
        _cover.AvailabilityChanged += Draw;
        _cover.FinaleEnded += async () => await _model.EndFinaleAsync();
        _replay.Click += async (_, _) => await _model.ReplayFinaleAsync();
    }

    public void Update(BookFinaleState state)
    {
        _model.Update(state);
        Draw();
    }

    protected override Task ConfirmAsync() => _model.ContinueAsync();

    protected override Task CancelAsync() => _model.CloseAsync();

    private void Draw()
    {
        if (!_model.IsLoaded) return;
        Title = _model.Title;
        var passages = _model.Passages;
        if (passages != _passages.Text)
        {
            _passages.Text = passages;
            // A live region is only read when told it changed.
            FrameworkElementAutomationPeer.FromElement(_passages)?.RaiseAutomationEvent(AutomationEvents.LiveRegionChanged);
        }
        _passages.Visibility = Visible.WithText(passages);
        _frame.Covers.CanMove = _model.MovesCover;
        var isDrawn = _cover.IsAvailable == true;
        _cover.ReadShare = _model.ReadShare(isDrawn, _frame.Covers.Moves);
        _cover.IsFinaleVisible = _model.IsFinaleVisible;
        _cover.Book = _model.Book;
        _check.Visibility = Visible.When(isDrawn && _model.IsCheckVisible);
        _replay.Visibility = Visible.When(isDrawn && _model.IsFinaleVisible);
        // Last, and where something moves only once it is drawn: it colors the whole cover, from the share it has.
        _cover.IsFinalePlaying = _model.IsFinalePlaying && (isDrawn || !_frame.Covers.Moves);
        _frame.Visibility = Visible.WhenNot(_cover.IsAvailable == false);
    }
}
