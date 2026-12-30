using BiblePlanner.Client.App;
using BiblePlanner.Client.ReadingPlan;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Controls;
using Microsoft.UI.Xaml.Media;

namespace BiblePlanner.App.ReadingPlan;

/// <summary>The Plans screen: the order, today's reading and the progress, above the weeks or beside them.</summary>
public sealed partial class ReadingPlanPage : UserControl
{
    private const double TwoColumnWidth = 860;
    private const double OverviewWidth = 400;

    // How long a day "skip to today" jumped to stays highlighted, as on the other apps.
    private readonly DispatcherTimer _flash = new() { Interval = TimeSpan.FromMilliseconds(1200) };
    private readonly MenuReporter _options;
    private Func<object, Task> _send = _ => Task.CompletedTask;

    public ReadingPlanPage()
    {
        Model = new ReadingPlanModel(screenEvent => _send(screenEvent));
        InitializeComponent();
        _options = new MenuReporter(OptionsButton.Flyout, () => Model.OpenOptionsAsync(), () => Model.DismissOptionsAsync());
        SizeChanged += (_, size) => ApplyLayout(size.NewSize.Width >= TwoColumnWidth);
        SideBySide.Follow(HeroButtons, ReadButton, MarkAsReadButton, PlaceHeroButtons);
        Model.ScrollRequested += number => DispatcherQueue.TryEnqueue(() => ScrollToWeek(number));
        Model.FlashStarted += _flash.Start;
        Model.PropertyChanged += (_, change) =>
        {
            if (change.PropertyName == nameof(Model.Plan)) OrderPicker.SelectedIndex = (int)Model.Plan;
        };
        _flash.Tick += async (_, _) =>
        {
            _flash.Stop();
            await Model.EndFlashAsync();
        };
    }

    public ReadingPlanModel Model { get; }

    /// <summary>Points the page at an open screen of the shared code, again after a restart.</summary>
    public ReadingPlanModel Connect(Func<object, Task> send)
    {
        _send = send;
        Model.Reset();
        // x:Bind in a UserControl starts when it loads, which a hidden navigation view may put off.
        Bindings.Update();
        return Model;
    }

    public void ApplyTexts(AppTexts texts)
    {
        var strings = texts.Strings;
        AutomationProperties.SetName(OrderPicker, strings.Get("windows_plan_order"));
        ChronologicalOption.Content = strings.Get("reading_plan_chronological_order");
        BooksOption.Content = strings.Get("reading_plan_book_order");
        MarkAsReadText.Text = strings.Get("reading_plan_mark_as_read");
        AutomationProperties.SetName(MarkAsReadButton, MarkAsReadText.Text);
        var options = strings.Get("reading_plan_more_options");
        AutomationProperties.SetName(OptionsButton, options);
        ToolTipService.SetToolTip(OptionsButton, options);
        StartDateItem.Text = strings.Get("reading_plan_edit_plan_start_day");
        DeleteProgressItem.Text = strings.Get("reading_plan_delete_progress_option");
        ProgressTitle.Text = strings.Get("reading_plan_progress_title");
        AutomationProperties.SetName(PlanProgressBar, ProgressTitle.Text);
        Model.UpdateTexts(texts);
        OrderPicker.SelectedIndex = (int)Model.Plan;
    }

    private void ApplyLayout(bool hasTwoColumns)
    {
        OverviewColumn.Width = hasTwoColumns ? new GridLength(OverviewWidth) : new GridLength(1, GridUnitType.Star);
        WeeksColumn.Width = hasTwoColumns ? new GridLength(1, GridUnitType.Star) : new GridLength(0);
        Layout.ColumnSpacing = hasTwoColumns ? 24 : 0;
        Grid.SetColumn(WeekList, hasTwoColumns ? 1 : 0);
        Grid.SetRow(WeekList, hasTwoColumns ? 0 : 1);
        Grid.SetRowSpan(WeekList, hasTwoColumns ? 2 : 1);
        Grid.SetRowSpan(Overview, hasTwoColumns ? 2 : 1);
    }

    private void PlaceHeroButtons(bool isBeside)
    {
        Grid.SetColumnSpan(ReadButton, isBeside ? 1 : 2);
        Grid.SetRow(MarkAsReadButton, isBeside ? 0 : 1);
        Grid.SetColumn(MarkAsReadButton, isBeside ? 1 : 0);
        Grid.SetColumnSpan(MarkAsReadButton, isBeside ? 1 : 2);
        MarkAsReadButton.Margin = new Thickness(0, isBeside ? 0 : 8, 0, 0);
    }

    private void ScrollToWeek(int number)
    {
        UpdateLayout();
        FindWeek(WeekList, number)?.StartBringIntoView(new BringIntoViewOptions { VerticalAlignmentRatio = 0 });
    }

    private static FrameworkElement? FindWeek(DependencyObject parent, int number)
    {
        for (var i = 0; i < VisualTreeHelper.GetChildrenCount(parent); i++)
        {
            var child = VisualTreeHelper.GetChild(parent, i);
            if (child is Expander { Tag: WeekModel week } expander && week.Number == number) return expander;
            if (FindWeek(child, number) is { } found) return found;
        }
        return null;
    }

    private async void OnOrderChanged(object sender, SelectionChangedEventArgs e)
    {
        if (OrderPicker.SelectedIndex >= 0) await Model.SelectPlanAsync((ReadingPlanType)OrderPicker.SelectedIndex);
    }

    private async void OnDayClick(object sender, RoutedEventArgs e)
    {
        if (sender is not CheckBox { Tag: DayModel day } box) return;
        // The click already flipped the box; the shared state decides what it shows.
        box.IsChecked = day.IsRead;
        await Model.ToggleDayReadAsync(day);
    }

    private async void OnDayOpen(object sender, RoutedEventArgs e)
    {
        if (sender is Button { Tag: DayModel day }) await Model.OpenDayAsync(day);
    }

    private async void OnStartDateClick(object sender, RoutedEventArgs e)
    {
        _options.Pick();
        await Model.EditStartDateAsync();
    }

    private async void OnDeleteProgressClick(object sender, RoutedEventArgs e)
    {
        _options.Pick();
        await Model.DeleteProgressAsync();
    }

    private async void OnWeekExpanding(Expander sender, ExpanderExpandingEventArgs args) => await SyncWeekAsync(sender);

    private async void OnWeekCollapsed(Expander sender, ExpanderCollapsedEventArgs args) => await SyncWeekAsync(sender);

    // Both also fire when the state itself opens or closes the week, which the model knows there is nothing to say about.
    private async Task SyncWeekAsync(Expander expander)
    {
        if (expander.Tag is WeekModel week) await Model.ExpandWeekAsync(week, expander.IsExpanded);
    }

    private async void OnMoreClick(object sender, RoutedEventArgs e)
    {
        if (sender is HyperlinkButton { Tag: SectionModel section }) await Model.ToggleSectionAsync(section);
    }

    private async void OnReadClick(object sender, RoutedEventArgs e) => await Model.ReadHeroAsync();

    private async void OnHeroClick(object sender, RoutedEventArgs e) => await Model.MarkHeroReadAsync();

    private async void OnSkipClick(object sender, RoutedEventArgs e) => await Model.SkipToTodayAsync();
}
