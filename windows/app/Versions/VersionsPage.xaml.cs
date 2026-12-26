using BiblePlanner.Client.App;
using BiblePlanner.Client.Localization;
using BiblePlanner.Client.Versions;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Controls;

namespace BiblePlanner.App.Versions;

/// <summary>The Bible versions by language: which one is read, and what is downloaded.</summary>
public sealed partial class VersionsPage : UserControl, IRoutePage
{
    private readonly MenuReporter _filterMenu;
    private AppStrings _strings;

    public VersionsPage(Func<object, Task> send, AppTexts texts)
    {
        _strings = texts.Strings;
        Model = new VersionsPageModel(send);
        InitializeComponent();
        _filterMenu = new MenuReporter(FilterMenu, () => Model.OpenFiltersAsync(), () => Model.DismissFiltersAsync());
        ApplyTexts(texts);
        Correction.Picked += async suggestion => await Model.SelectSuggestionAsync(suggestion);
        Model.PropertyChanged += (_, change) =>
        {
            if (change.PropertyName == nameof(Model.Filters)) ShowFilters();
            // Not while the box has the same text, which setting it again would move the cursor of.
            if (change.PropertyName == nameof(Model.Search) && SearchBox.Text != Model.Search) SearchBox.Text = Model.Search;
        };
    }

    public VersionsPageModel Model { get; }

    public void ApplyTexts(AppTexts texts)
    {
        _strings = texts.Strings;
        AutomationProperties.SetName(LoadingRing, _strings.Get("windows_loading"));
        PageTitle.Text = _strings.Get("bible_version_title");
        Description.Text = _strings.Get("bible_version_description");
        FailedText.Text = _strings.Get("bible_version_load_error");
        RetryButton.Content = _strings.Get("bible_version_try_again");
        SearchBox.PlaceholderText = _strings.Get("bible_version_search");
        AutomationProperties.SetName(SearchBox, SearchBox.PlaceholderText);
        SetLabel(FilterButton, "search_filter");
        Correction.Label = _strings.Get("search_did_you_mean");
        NoResultsTitle.Text = _strings.Get("bible_version_no_results_title");
        ClearButton.Content = _strings.Get("bible_version_clear_filters");
        Model.UpdateTexts(texts);
    }

    public void Leave() => FilterMenu.Hide();

    public Task GoBackAsync() => Model.GoBackAsync();

    private void SetLabel(object control, string name)
    {
        var label = _strings.Get(name);
        AutomationProperties.SetName((DependencyObject)control, label);
        ToolTipService.SetToolTip((DependencyObject)control, label);
    }

    private void ShowFilters()
    {
        FilterMenu.Items.Clear();
        foreach (var filter in Model.Filters)
        {
            var item = new ToggleMenuFlyoutItem { Text = filter.Text, IsChecked = filter.IsSelected };
            item.Click += async (_, _) =>
            {
                _filterMenu.Pick();
                // The click already flipped the item; the shared state decides what it shows.
                item.IsChecked = filter.IsSelected;
                await Model.ToggleFilterAsync(filter);
            };
            FilterMenu.Items.Add(item);
            if (filter.Language is null) FilterMenu.Items.Add(new MenuFlyoutSeparator());
        }
    }

    private static VersionModel VersionOf(object sender) => (VersionModel)((FrameworkElement)sender).Tag;

    private void OnDeleteLoaded(object sender, RoutedEventArgs e) => SetLabel(sender, "bible_version_delete");

    private void OnDownloadLoaded(object sender, RoutedEventArgs e) => SetLabel(sender, "bible_version_download");

    private void OnPauseLoaded(object sender, RoutedEventArgs e) => SetLabel(sender, "bible_version_pause");

    private void OnResumeLoaded(object sender, RoutedEventArgs e) => SetLabel(sender, "bible_version_resume");

    private void OnUpdateLoaded(object sender, RoutedEventArgs e) => SetLabel(sender, "bible_version_update");

    private async void OnSelectClick(object sender, RoutedEventArgs e)
    {
        var version = VersionOf(sender);
        // The click already picked it; the shared state decides which one is.
        ((RadioButton)sender).IsChecked = version.IsSelected;
        await Model.SelectAsync(version);
    }

    private async void OnDownloadClick(object sender, RoutedEventArgs e) => await Model.DownloadAsync(VersionOf(sender));

    private async void OnPauseClick(object sender, RoutedEventArgs e) => await Model.PauseAsync(VersionOf(sender));

    private async void OnResumeClick(object sender, RoutedEventArgs e) => await Model.ResumeAsync(VersionOf(sender));

    private async void OnUpdateClick(object sender, RoutedEventArgs e) => await Model.UpdateVersionAsync(VersionOf(sender));

    private async void OnDeleteClick(object sender, RoutedEventArgs e) => await Model.DeleteAsync(VersionOf(sender));

    private async void OnSearchChanged(AutoSuggestBox sender, AutoSuggestBoxTextChangedEventArgs args) =>
        await Model.SearchAsync(sender.Text);

    private async void OnClearClick(object sender, RoutedEventArgs e) => await Model.ClearFiltersAsync();

    private async void OnRetryClick(object sender, RoutedEventArgs e) => await Model.RetryAsync();
}
