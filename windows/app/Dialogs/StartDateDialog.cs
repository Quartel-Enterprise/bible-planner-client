using BiblePlanner.Client.Dialogs;
using BiblePlanner.Client.Localization;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;

namespace BiblePlanner.App.Dialogs;

/// <summary>The day the plan starts on.</summary>
public sealed partial class StartDateDialog : RouteDialog
{
    private readonly Func<object, Task> _send;
    private readonly CalendarView _calendar;
    private bool _isLoaded;

    public StartDateDialog(AppStrings strings, Func<object, Task> send)
    {
        _send = send;
        _calendar = new CalendarView
        {
            HorizontalAlignment = HorizontalAlignment.Stretch,
            Language = strings.Culture.Name,
            FirstDayOfWeek = (Windows.Globalization.DayOfWeek)(int)strings.Culture.DateTimeFormat.FirstDayOfWeek,
        };
        Title = strings.Get("reading_plan_edit_plan_start_day");
        PrimaryButtonText = strings.Get("edit_plan_start_date_ok");
        CloseButtonText = strings.Get("edit_plan_start_date_cancel");
        DefaultButton = ContentDialogButton.Primary;
        IsPrimaryButtonEnabled = false;
        Content = _calendar;
        // Picking the picked day again clears it.
        _calendar.SelectedDatesChanged += (_, _) => IsPrimaryButtonEnabled = _calendar.SelectedDates.Count > 0;
    }

    public void Update(StartDateState state)
    {
        // Only the first date: one that arrives later must not undo what is being picked.
        if (_isLoaded || state.InitialDate is not { } date) return;
        _isLoaded = true;
        _calendar.SelectedDates.Add(date.ToControl());
        _calendar.SetDisplayDate(date.ToControl());
    }

    protected override Task ConfirmAsync() => _calendar.SelectedDates is [var date, ..]
        ? _send(DialogEvents.SaveStartDate(date.ToDate()))
        : CancelAsync();

    protected override Task CancelAsync() => _send(DialogEvents.Cancel);
}
