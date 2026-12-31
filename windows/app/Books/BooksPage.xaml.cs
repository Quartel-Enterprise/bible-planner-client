using BiblePlanner.App.Covers;
using BiblePlanner.Client.App;
using BiblePlanner.Client.Books;
using BiblePlanner.Client.Bridge;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Input;

namespace BiblePlanner.App.Books;

/// <summary>The Books screen: the search and its options, above the books by group or the ones it found.</summary>
public sealed partial class BooksPage : UserControl, ICoverHost
{
    private readonly MenuReporter _filterMenu;
    private readonly MenuReporter _viewMenu;
    private Func<object, Task> _send = _ => Task.CompletedTask;

    public BooksPage()
    {
        Model = new BooksModel(screenEvent => _send(screenEvent));
        Covers = new CoverStage(this);
        InitializeComponent();
        _filterMenu = new MenuReporter(FilterButton.Flyout, () => Model.OpenFiltersAsync(), () => Model.DismissFiltersAsync());
        _viewMenu = new MenuReporter(ViewButton.Flyout, () => Model.OpenSortAsync(), () => Model.DismissSortAsync());
        (ReadItem.Tag, UnreadItem.Tag, FavoritesItem.Tag) = (BookFilter.OnlyRead, BookFilter.OnlyUnread, BookFilter.Favorites);
        (ListItem.Tag, GridItem.Tag) = (BookLayout.List, BookLayout.Grid);
        (GridMediumItem.Tag, GridDenseItem.Tag) = (BookLayout.GridMedium, BookLayout.GridDense);
        (AscendingItem.Tag, DescendingItem.Tag) =
            (NameSortOrder.AlphabeticalAscending, NameSortOrder.AlphabeticalDescending);
        Model.Updated += ShowOptions;
        Correction.Picked += async suggestion => await Model.SelectSuggestionAsync(suggestion);
        Model.PropertyChanged += (_, change) =>
        {
            // Not while the box has the same text, which setting it again would move the cursor of.
            if (change.PropertyName == nameof(Model.Search) && SearchBox.Text != Model.Search) SearchBox.Text = Model.Search;
        };
    }

    public BooksModel Model { get; }

    public CoverStage Covers { get; }

    /// <summary>Points the page at an open screen of the shared code, again after a restart.</summary>
    public BooksModel Connect(BridgeClient bridge, Func<object, Task> send)
    {
        _send = send;
        Covers.Bridge = bridge;
        Model.Reset();
        return Model;
    }

    public void ApplyTexts(AppTexts texts)
    {
        var strings = texts.Strings;
        AutomationProperties.SetName(LoadingRing, strings.Get("windows_loading"));
        SearchBox.PlaceholderText = strings.Get("books_search");
        AutomationProperties.SetName(SearchBox, strings.Get("books_search_icon"));
        Labels.Set(FilterButton, strings.Get("search_filter"));
        Labels.Set(ViewButton, strings.Get("windows_view_options"));
        ReadItem.Text = strings.Get("books_filter_read");
        UnreadItem.Text = strings.Get("books_filter_unread");
        FavoritesItem.Text = strings.Get("books_filter_favorites");
        ListItem.Text = strings.Get("books_layout_list");
        GridItem.Text = strings.Get("books_layout_grid_spacious");
        GridMediumItem.Text = strings.Get("books_layout_grid_medium");
        GridDenseItem.Text = strings.Get("books_layout_grid_dense");
        BibleOrderItem.Text = strings.Get("windows_sort_bible_order");
        AscendingItem.Text = strings.Get("search_sort_alphabetical_ascending");
        DescendingItem.Text = strings.Get("search_sort_alphabetical_descending");
        AllItem.Text = strings.Get("books_all_testaments");
        OldItem.Text = texts.TestamentTitle(nameof(TestamentFilter.OldTestament));
        NewItem.Text = texts.TestamentTitle(nameof(TestamentFilter.NewTestament));
        Correction.Label = strings.Get("search_did_you_mean");
        PassagesTitle.Text = strings.Get("books_search_go_to");
        EmptyTitle.Text = strings.Get("books_empty_title");
        EmptyMessage.Text = strings.Get("books_empty_message");
        Model.UpdateTexts(texts);
    }

    public void Handle(BooksAction action)
    {
        if (action.Type == BooksAction.ScrollToTop) Scroller.ChangeView(null, 0, null, disableAnimation: true);
    }

    private void ShowOptions()
    {
        Covers.CanMove = Model.MovesCovers;
        foreach (var item in new[] { ReadItem, UnreadItem, FavoritesItem })
        {
            item.IsChecked = Model.Filters.Contains((BookFilter)item.Tag);
        }
        foreach (var item in new[] { ListItem, GridItem, GridMediumItem, GridDenseItem })
        {
            item.IsChecked = Model.Layout == (BookLayout)item.Tag;
        }
        foreach (var item in new[] { BibleOrderItem, AscendingItem, DescendingItem })
        {
            item.IsChecked = Model.SortOrder == (NameSortOrder?)item.Tag;
        }
        TestamentBar.SelectedItem = TestamentBar.Items[(int)Model.Testament];
    }

    private async void OnSearchChanged(AutoSuggestBox sender, AutoSuggestBoxTextChangedEventArgs args) =>
        await Model.SearchAsync(sender.Text);

    private void OnSearchKey(KeyboardAccelerator sender, KeyboardAcceleratorInvokedEventArgs args) =>
        args.Handled = SearchBox.Focus(FocusState.Keyboard);

    private async void OnSearchSubmitted(AutoSuggestBox sender, AutoSuggestBoxQuerySubmittedEventArgs args) =>
        await Model.SubmitSearchAsync();

    private async void OnPassageClick(object sender, RoutedEventArgs e)
    {
        if (sender is Button { Tag: PassageItem passage }) await Model.OpenPassageAsync(passage);
    }

    private async void OnTestamentChanged(SelectorBar sender, SelectorBarSelectionChangedEventArgs args)
    {
        var index = sender.Items.IndexOf(sender.SelectedItem);
        if (index >= 0) await Model.SelectTestamentAsync((TestamentFilter)index);
    }

    private async void OnFilterClick(object sender, RoutedEventArgs e)
    {
        _filterMenu.Pick();
        // The click already flipped the item; the shared state decides what it shows.
        ShowOptions();
        await Model.ToggleFilterAsync((BookFilter)((FrameworkElement)sender).Tag);
    }

    private async void OnLayoutClick(object sender, RoutedEventArgs e)
    {
        // Not a pick for the menu: a layout leaves the shared sort menu open, which only its dismissal closes.
        ShowOptions();
        await Model.SelectLayoutAsync((BookLayout)((FrameworkElement)sender).Tag);
    }

    private async void OnSortClick(object sender, RoutedEventArgs e)
    {
        _viewMenu.Pick();
        ShowOptions();
        await Model.SelectSortOrderAsync((NameSortOrder?)((FrameworkElement)sender).Tag);
    }

    private async void OnBookClick(object sender, RoutedEventArgs e)
    {
        if (sender is Button { Tag: BookModel book }) await Model.OpenBookAsync(book);
    }

    private async void OnFavoriteClick(object sender, RoutedEventArgs e)
    {
        if (sender is FavoriteButton { Tag: BookModel book }) await Model.ToggleFavoriteAsync(book);
    }
}
