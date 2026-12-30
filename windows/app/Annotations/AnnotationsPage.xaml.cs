using BiblePlanner.App.Dialogs;
using BiblePlanner.App.Reader;
using BiblePlanner.Client.Annotations;
using BiblePlanner.Client.App;
using BiblePlanner.Client.Localization;
using BiblePlanner.Client.Verses;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Input;
using Microsoft.UI.Xaml.Media;

namespace BiblePlanner.App.Annotations;

/// <summary>What was highlighted, saved or noted, by when, with a search and its filters.</summary>
public sealed partial class AnnotationsPage : UserControl, IRoutePage
{
    private readonly DialogQueue _dialogs;
    private readonly Action<AppNotice> _showNotice;
    private readonly MenuReporter _bookMenu;
    private readonly MenuReporter _periodMenu;
    private AppStrings _strings;
    private RouteDialog? _rangeDialog;
    private RouteDialog? _removalDialog;
    private MenuFlyout? _itemMenu;

    public AnnotationsPage(Func<object, Task> send, DialogQueue dialogs, Action<AppNotice> showNotice, AppTexts texts)
    {
        (_dialogs, _showNotice, _strings) = (dialogs, showNotice, texts.Strings);
        Model = new AnnotationsPageModel(send);
        InitializeComponent();
        _bookMenu = new MenuReporter(BookMenu, () => Model.OpenBooksAsync(), () => Model.DismissMenuAsync());
        _periodMenu = new MenuReporter(PeriodMenu, () => Model.OpenPeriodsAsync(), () => Model.DismissMenuAsync());
        ApplyTexts(texts);
        Model.PropertyChanged += (_, change) => OnModelChanged(change.PropertyName);
    }

    public AnnotationsPageModel Model { get; }

    public static Brush? Tint(HighlightColor? color) => color is { } tint ? VerseInk.BrushOf(tint, tint.Opacity) : null;

    public static Brush Swatch(HighlightColor color) => VerseInk.BrushOf(color);

    public void ApplyTexts(AppTexts texts)
    {
        _strings = texts.Strings;
        AutomationProperties.SetName(LoadingRing, _strings.Get("windows_loading"));
        PageTitle.Text = _strings.Get("annotations_title");
        SearchBox.PlaceholderText = _strings.Get("annotations_search_hint");
        AutomationProperties.SetName(SearchBox, _strings.Get("annotations_search"));
        AutomationProperties.SetName(ColorList, _strings.Get("annotations_highlight_color_section"));
        ClearButton.Content = _strings.Get("annotations_clear_filters");
        NoResultsClearButton.Content = _strings.Get("annotations_no_results_clear");
        Model.UpdateTexts(texts);
    }

    public void Handle(AnnotationsAction action)
    {
        if (action.Type == AnnotationsAction.Removed) _showNotice(AppNotice.Success(_strings.Get("annotations_annotation_removed")));
    }

    public void Leave()
    {
        BookMenu.Hide();
        PeriodMenu.Hide();
        _itemMenu?.Hide();
        _rangeDialog?.Dismiss();
        _removalDialog?.Dismiss();
    }

    public Task GoBackAsync() => Model.GoBackAsync();

    private void OnModelChanged(string? property)
    {
        switch (property)
        {
            // Not while the box has the same text, which setting it again would move the cursor of.
            case nameof(Model.Search) when SearchBox.Text != Model.Search:
                SearchBox.Text = Model.Search;
                break;
            case nameof(Model.Types):
                ShowTypes();
                break;
            case nameof(Model.Books):
                Fill(BookMenu, _bookMenu, Model.Books, item => (item.Text, item.IsSelected), Model.SelectBookAsync);
                break;
            case nameof(Model.Periods):
                Fill(PeriodMenu, _periodMenu, Model.Periods, item => (item.Text, item.IsSelected), Model.SelectPeriodAsync);
                break;
            case nameof(Model.Book):
                AutomationProperties.SetName(BookButton, $"{_strings.Get("annotations_filter_book")}, {Model.Book}");
                break;
            case nameof(Model.Period):
                AutomationProperties.SetName(PeriodButton, $"{_strings.Get("annotations_filter_date")}, {Model.Period}");
                break;
            case nameof(Model.RangePicker):
                _rangeDialog?.Dismiss();
                _rangeDialog = Model.RangePicker is { } range ? new RangeDialog(range, _strings, Model) : null;
                if (_rangeDialog is not null) _dialogs.Show(_rangeDialog);
                break;
            case nameof(Model.RemovalTitle):
                ShowRemoval();
                break;
        }
    }

    private void ShowTypes()
    {
        if (TypeBar.Items.Count != Model.Types.Count)
        {
            TypeBar.Items.Clear();
            foreach (var _ in Model.Types) TypeBar.Items.Add(new SelectorBarItem());
        }
        for (var i = 0; i < Model.Types.Count; i++) TypeBar.Items[i].Text = Model.Types[i].Text;
        var selected = Model.Types.ToList().FindIndex(item => item.IsSelected);
        TypeBar.SelectedItem = selected < 0 ? null : TypeBar.Items[selected];
    }

    private static void Fill<T>(
        MenuFlyout menu,
        MenuReporter reporter,
        IReadOnlyList<T> options,
        Func<T, (string Text, bool IsSelected)> show,
        Func<T, Task> pick)
    {
        menu.Items.Clear();
        foreach (var option in options)
        {
            var (text, isSelected) = show(option);
            var item = new ToggleMenuFlyoutItem { Text = text, IsChecked = isSelected };
            item.Click += async (_, _) =>
            {
                reporter.Pick();
                // The click already flipped the item; the shared state decides what it shows.
                item.IsChecked = isSelected;
                await pick(option);
            };
            menu.Items.Add(item);
        }
    }

    private void ShowRemoval()
    {
        _removalDialog?.Dismiss();
        _removalDialog = null;
        if (Model.RemovalTitle == "") return;
        _removalDialog = new QuestionDialog(
            Model.RemovalTitle,
            _strings.Get("annotations_remove_body"),
            _strings.Get("annotations_remove"),
            _strings.Get("annotations_cancel"),
            () => Model.ConfirmRemovalAsync(),
            () => Model.CancelRemovalAsync());
        _dialogs.Show(_removalDialog);
    }

    private static T Of<T>(object sender) => (T)((FrameworkElement)sender).Tag;

    private async void OnItemClick(object sender, RoutedEventArgs e) => await Model.OpenAsync(Of<AnnotationModel>(sender));

    private void OnMoreClick(object sender, RoutedEventArgs e)
    {
        var annotation = Of<AnnotationModel>(sender);
        var menu = new MenuFlyout();
        var reporter = new MenuReporter(menu, () => Model.OpenItemMenuAsync(annotation), () => Model.DismissItemMenuAsync());
        void Add(string text, string glyph, Func<AnnotationModel, Task> choose)
        {
            var item = new MenuFlyoutItem { Text = _strings.Get(text), Icon = new FontIcon { Glyph = glyph } };
            item.Click += async (_, _) =>
            {
                reporter.Pick();
                await choose(annotation);
            };
            menu.Items.Add(item);
        }
        Add("annotations_open_in_chapter", "\uE8A7", Model.OpenInChapterAsync);
        Add(annotation.HasNote ? "annotations_edit_note" : "annotations_add_note", "\uE70B", Model.OpenNoteAsync);
        Add("annotations_share", "\uE72D", Model.ShareAsync);
        Add("annotations_remove", "\uE74D", Model.RemoveAsync);
        _itemMenu = menu;
        menu.ShowAt((FrameworkElement)sender);
    }

    private async void OnTypeChanged(SelectorBar sender, SelectorBarSelectionChangedEventArgs args)
    {
        var index = sender.Items.IndexOf(sender.SelectedItem);
        // Also raised when the shared state picks it, which must not send it back: that would turn the filter off.
        if (index >= 0 && index < Model.Types.Count && !Model.Types[index].IsSelected) await Model.SelectTypeAsync(Model.Types[index]);
    }

    private async void OnColorClick(object sender, RoutedEventArgs e)
    {
        var color = Of<ColorItem>(sender);
        // The click already flipped it; the shared state decides which one is on.
        ((Microsoft.UI.Xaml.Controls.Primitives.ToggleButton)sender).IsChecked = color.IsSelected;
        await Model.SelectColorAsync(color);
    }

    private async void OnUseVersionClick(object sender, RoutedEventArgs e) =>
        await Model.UseVersionAsync(Of<OtherVersionItem>(sender));

    private async void OnSearchChanged(AutoSuggestBox sender, AutoSuggestBoxTextChangedEventArgs args) =>
        await Model.SearchAsync(sender.Text);

    private void OnSearchKey(KeyboardAccelerator sender, KeyboardAcceleratorInvokedEventArgs args) =>
        args.Handled = SearchBox.Focus(FocusState.Keyboard);

    private async void OnClearClick(object sender, RoutedEventArgs e) => await Model.ClearFiltersAsync();
}
