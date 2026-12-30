using BiblePlanner.App.Dialogs;
using BiblePlanner.Client.App;
using BiblePlanner.Client.Days;
using BiblePlanner.Client.ReadingPlan;
using BiblePlanner.Client.Studies;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Controls;

namespace BiblePlanner.App.Days;

/// <summary>A day of the plan: its passages and notes, with its dates under them or beside them.</summary>
public sealed partial class DayPage : UserControl, IRoutePage
{
    private const double TwoColumnWidth = 860;
    private const double DatesWidth = 320;
    // Under it the title and its buttons don't fit side by side.
    private const double TitleBesideButtonsWidth = 600;

    private readonly DialogQueue _dialogs;
    private readonly Action<string> _showNotice;
    private AppTexts _texts;
    private ReadDateDialog? _dateDialog;

    public DayPage(
        Func<object, Task> send,
        Func<object, Task> sendToStudy,
        DialogQueue dialogs,
        Action<string> showNotice,
        AppTexts texts)
    {
        (_dialogs, _showNotice, _texts) = (dialogs, showNotice, texts);
        Model = new DayPageModel(send);
        Study = new DayStudyCardModel(sendToStudy);
        InitializeComponent();
        ApplyTexts(texts);
        SizeChanged += (_, size) =>
        {
            ApplyLayout(size.NewSize.Width >= TwoColumnWidth);
            PlaceButtons(size.NewSize.Width >= TitleBesideButtonsWidth);
        };
        Model.DatePickerChanged += ShowDatePicker;
        Model.PropertyChanged += (_, change) =>
        {
            // Not while the box has the same text, which setting it again would move the cursor of.
            if (change.PropertyName == nameof(Model.Notes) && !Model.IsNotesText(NotesBox.Text)) NotesBox.Text = Model.Notes;
        };
    }

    public DayPageModel Model { get; }
    public DayStudyCardModel Study { get; }

    public void ApplyTexts(AppTexts texts)
    {
        _texts = texts;
        var strings = texts.Strings;
        AutomationProperties.SetName(LoadingRing, strings.Get("windows_loading"));
        AskAiText.Text = strings.Get("day_ask_ai");
        AutomationProperties.SetName(AskAiButton, AskAiText.Text);
        PassagesTitle.Text = strings.Get("day_passages");
        PlannedTitle.Text = strings.Get("day_planned_read_date");
        CompletedTitle.Text = strings.Get("day_completed_date");
        EditDateButton.Content = strings.Get("day_edit");
        AutomationProperties.SetName(EditDateButton, $"{strings.Get("day_edit")}, {CompletedTitle.Text}");
        NotesTitle.Text = strings.Get("day_notes");
        NotesBox.PlaceholderText = strings.Get("day_notes_placeholder");
        AutomationProperties.SetName(NotesBox, NotesTitle.Text);
        var clear = strings.Get("day_clear_notes");
        AutomationProperties.SetName(ClearNotesButton, clear);
        ToolTipService.SetToolTip(ClearNotesButton, clear);
        Model.UpdateTexts(texts);
        Study.UpdateTexts(texts);
    }

    public void Handle(DayAction action)
    {
        if (action.Type == "clearFocus") ToggleDayButton.Focus(FocusState.Programmatic);
        else if (Model.MessageOf(action) is { } message) _showNotice(message);
    }

    public void Handle(StudyNotice notice)
    {
        if (notice.Text(_texts.Strings) is { } text) _showNotice(text);
    }

    public void Leave() => ShowDatePicker(null);

    public Task GoBackAsync() => Model.GoBackAsync();

    private void ShowDatePicker(DatePickerState? picker)
    {
        _dateDialog?.Dismiss();
        _dateDialog = null;
        if (picker is null) return;
        _dateDialog = new ReadDateDialog(picker, _texts.Strings, Model);
        _dialogs.Show(_dateDialog);
    }

    private void ApplyLayout(bool hasTwoColumns)
    {
        DatesColumn.Width = new GridLength(hasTwoColumns ? DatesWidth : 0);
        Layout.ColumnSpacing = hasTwoColumns ? 24 : 0;
        Grid.SetColumn(Dates, hasTwoColumns ? 1 : 0);
        Grid.SetRow(Dates, hasTwoColumns ? 1 : 2);
        Grid.SetRowSpan(Dates, hasTwoColumns ? 3 : 1);
        Grid.SetRow(NotesCard, hasTwoColumns ? 2 : 3);
        // One gap less, since the row the dates leave empty would keep its own.
        Grid.SetRowSpan(NotesCard, hasTwoColumns ? 2 : 1);
    }

    private void PlaceButtons(bool isBesideTitle)
    {
        Grid.SetRow(DayButtons, isBesideTitle ? 0 : 1);
        Grid.SetColumn(DayButtons, isBesideTitle ? 1 : 0);
        Grid.SetColumnSpan(DayButtons, isBesideTitle ? 1 : 2);
        DayButtons.Margin = new Thickness(0, isBesideTitle ? 0 : 12, 0, 0);
    }

    private async void OnPassageClick(object sender, RoutedEventArgs e)
    {
        if (sender is not CheckBox { Tag: PassageModel passage } box) return;
        // The click already flipped the box; the shared state decides what it shows.
        box.IsChecked = passage.IsRead;
        await Model.TogglePassageAsync(passage);
    }

    private async void OnPassageOpen(object sender, RoutedEventArgs e)
    {
        if (sender is Button { Tag: PassageModel passage }) await Model.OpenPassageAsync(passage);
    }

    private async void OnToggleDayClick(object sender, RoutedEventArgs e) => await Model.ToggleDayAsync();

    private async void OnStudyClick(object sender, RoutedEventArgs e) => await Study.OpenAsync();

    private async void OnAskAiClick(object sender, RoutedEventArgs e) => await Model.AskAiAsync();

    private async void OnEditDateClick(object sender, RoutedEventArgs e) => await Model.EditDateAsync();

    private async void OnClearNotesClick(object sender, RoutedEventArgs e) => await Model.ClearNotesAsync();

    private async void OnNotesFocus(object sender, RoutedEventArgs e) => await Model.FocusNotesAsync();

    private async void OnNotesChanged(object sender, TextChangedEventArgs e) => await Model.ChangeNotesAsync(NotesBox.Text);
}
