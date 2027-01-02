using BiblePlanner.App.Covers;
using BiblePlanner.Client.App;
using BiblePlanner.Client.Books;
using BiblePlanner.Client.Bridge;
using BiblePlanner.Client.Episodes;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Input;

namespace BiblePlanner.App.Episodes;

/// <summary>The Episodes screen: what to go on hearing, above the series of every book or the ones a search found.</summary>
public sealed partial class EpisodesPage : UserControl, ICoverHost
{
    private readonly MenuReporter _filterMenu;
    private readonly MenuReporter _sortMenu;
    private readonly ToggleMenuFlyoutItem[] _filterItems;
    private Func<object, Task> _send = _ => Task.CompletedTask;

    public EpisodesPage()
    {
        Model = new EpisodesModel(screenEvent => _send(screenEvent));
        Covers = new CoverStage(this);
        InitializeComponent();
        _filterMenu = new MenuReporter(FilterButton.Flyout, () => Model.OpenFiltersAsync(), () => Model.DismissFiltersAsync());
        _sortMenu = new MenuReporter(SortButton.Flyout, () => Model.OpenSortAsync(), () => Model.DismissSortAsync());
        _filterItems = [OldItem, NewItem, NotStartedItem, InProgressItem, CompletedItem, DownloadedItem];
        (OldItem.Tag, NewItem.Tag, NotStartedItem.Tag) =
            (EpisodeFilter.OldTestament, EpisodeFilter.NewTestament, EpisodeFilter.NotStarted);
        (InProgressItem.Tag, CompletedItem.Tag, DownloadedItem.Tag) =
            (EpisodeFilter.InProgress, EpisodeFilter.Completed, EpisodeFilter.Downloaded);
        (AscendingItem.Tag, DescendingItem.Tag) =
            (NameSortOrder.AlphabeticalAscending, NameSortOrder.AlphabeticalDescending);
        Model.Updated += ShowOptions;
        Correction.Picked += async suggestion => await Model.SelectSuggestionAsync(suggestion);
        Failure.RetryClicked += async () => await Model.RetryAsync();
        ConnectionView.RetryRequested += async () => await Model.RetryAsync();
        Model.PropertyChanged += (_, change) =>
        {
            // Not while the box has the same text, which setting it again would move the cursor of.
            if (change.PropertyName == nameof(Model.Search) && SearchBox.Text != Model.Search) SearchBox.Text = Model.Search;
            // Behind a failure they would keep their files, and go on moving.
            if (change.PropertyName == nameof(Model.IsLoaded)) Covers.CanMove = Model.IsLoaded;
        };
    }

    /// <summary>What the shared code tells once, for the window to show.</summary>
    public event Action<AppNotice>? Notified;

    public EpisodesModel Model { get; }

    /// <summary>They may move while the page shows its content: the model already leaves out the ones that may not.</summary>
    public CoverStage Covers { get; }

    private AppTexts? Texts { get; set; }

    /// <summary>Points the page at an open screen of the shared code, again after a restart.</summary>
    public EpisodesModel Connect(BridgeClient bridge, Func<object, Task> send)
    {
        _send = send;
        Covers.Bridge = bridge;
        Model.Reset();
        return Model;
    }

    public void ApplyTexts(AppTexts texts)
    {
        Texts = texts;
        var strings = texts.Strings;
        AutomationProperties.SetName(LoadingRing, strings.Get("windows_loading"));
        SearchBox.PlaceholderText = strings.Get("episodes_search");
        AutomationProperties.SetName(SearchBox, strings.Get("episodes_search_icon"));
        Labels.Set(FilterButton, strings.Get("search_filter"));
        Labels.Set(SortButton, strings.Get("windows_view_options"));
        OldItem.Text = strings.Get("episodes_filter_old_testament");
        NewItem.Text = strings.Get("episodes_filter_new_testament");
        NotStartedItem.Text = strings.Get("episodes_filter_not_started");
        InProgressItem.Text = strings.Get("episodes_filter_in_progress");
        CompletedItem.Text = strings.Get("episodes_filter_completed");
        DownloadedItem.Text = strings.Get("episodes_filter_downloaded");
        BibleOrderItem.Text = strings.Get("windows_sort_bible_order");
        AscendingItem.Text = strings.Get("search_sort_alphabetical_ascending");
        DescendingItem.Text = strings.Get("search_sort_alphabetical_descending");
        Correction.Label = strings.Get("search_did_you_mean");
        EpisodesTitle.Text = strings.Get("episodes_search_episodes");
        PartialFailure.Text = strings.Get("episodes_partial_failed");
        PartialRetry.Content = strings.Get("episodes_retry");
        Failure.RetryText = strings.Get("episodes_retry");
        EmptyText.Text = strings.Get("episodes_empty_search");
        Model.UpdateTexts(texts);
    }

    public void Handle(EpisodeNotice notice)
    {
        if (Texts is { } texts) Notified?.Invoke(notice.ToNotice(texts.Strings));
    }

    private void ShowOptions()
    {
        foreach (var item in _filterItems) item.IsChecked = Model.Filters.Contains((EpisodeFilter)item.Tag);
        foreach (var item in new[] { BibleOrderItem, AscendingItem, DescendingItem })
        {
            item.IsChecked = Model.SortOrder == (NameSortOrder?)item.Tag;
        }
    }

    private async void OnSearchChanged(AutoSuggestBox sender, AutoSuggestBoxTextChangedEventArgs args) =>
        await Model.SearchAsync(sender.Text);

    private void OnSearchKey(KeyboardAccelerator sender, KeyboardAcceleratorInvokedEventArgs args) =>
        args.Handled = SearchBox.Focus(FocusState.Keyboard);

    private async void OnSearchSubmitted(AutoSuggestBox sender, AutoSuggestBoxQuerySubmittedEventArgs args) =>
        await Model.SubmitSearchAsync();

    private async void OnFilterClick(object sender, RoutedEventArgs e)
    {
        _filterMenu.Pick();
        // The click already flipped the item; the shared state decides what it shows.
        ShowOptions();
        await Model.ToggleFilterAsync((EpisodeFilter)((FrameworkElement)sender).Tag);
    }

    private async void OnSortClick(object sender, RoutedEventArgs e)
    {
        _sortMenu.Pick();
        ShowOptions();
        await Model.SelectSortOrderAsync((NameSortOrder?)((FrameworkElement)sender).Tag);
    }

    private void OnSizeChanged(object sender, SizeChangedEventArgs e) => ContinuePicture.Fit(e.NewSize.Width, widest: 192);

    private async void OnContinueClick(object sender, RoutedEventArgs e) => await Model.ContinueAsync();

    private async void OnProContinuationClick(object sender, RoutedEventArgs e) => await Model.ContinueWithProAsync();

    private async void OnRetryClick(object sender, RoutedEventArgs e) => await Model.RetryAsync();

    private async void OnEpisodeOpened(EpisodeModel episode) => await Model.OpenEpisodeAsync(episode);

    private async void OnSeriesClick(object sender, RoutedEventArgs e)
    {
        if (sender is Button { Tag: SeriesCardModel series }) await Model.OpenSeriesAsync(series);
    }
}
