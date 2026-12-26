using BiblePlanner.Client.Days;
using BiblePlanner.Client.Localization;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Automation;
using Microsoft.UI.Xaml.Controls;

namespace BiblePlanner.App.Dialogs;

/// <summary>When the day was completed. The date and the time are one form here, which the model sends together.</summary>
public sealed partial class ReadDateDialog : RouteDialog
{
    private readonly DayPageModel _model;
    private readonly CalendarDatePicker _date;
    private readonly TimePicker _time;

    public ReadDateDialog(DatePickerState picker, AppStrings strings, DayPageModel model)
    {
        _model = model;
        var culture = strings.Culture;
        _date = new CalendarDatePicker
        {
            HorizontalAlignment = HorizontalAlignment.Stretch,
            Language = culture.Name,
            MaxDate = picker.LatestDate.ToControl(),
            Date = picker.InitialDate.ToControl(),
        };
        _time = new TimePicker
        {
            Header = strings.Get("day_select_time"),
            HorizontalAlignment = HorizontalAlignment.Stretch,
            Language = culture.Name,
            ClockIdentifier = culture.DateTimeFormat.ShortTimePattern.Contains('H') ? "24HourClock" : "12HourClock",
            SelectedTime = new TimeSpan(picker.InitialHour, picker.InitialMinute, 0),
        };
        Title = strings.Get("day_completed_date");
        AutomationProperties.SetName(_date, strings.Get("day_completed_date"));
        PrimaryButtonText = strings.Get("day_ok");
        CloseButtonText = strings.Get("day_cancel");
        DefaultButton = ContentDialogButton.Primary;
        Content = new StackPanel { Spacing = 16, Children = { _date, _time } };
        // Picking the picked day again clears it.
        _date.DateChanged += (_, _) => IsPrimaryButtonEnabled = _date.Date is not null;
    }

    protected override Task ConfirmAsync() => _date.Date is { } date && _time.SelectedTime is { } time
        ? _model.SaveDateAsync(date.ToDate(), TimeOnly.FromTimeSpan(time))
        : CancelAsync();

    protected override Task CancelAsync() => _model.DismissDateAsync();
}
