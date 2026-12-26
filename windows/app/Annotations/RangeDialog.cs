using BiblePlanner.App.Dialogs;
using BiblePlanner.Client.Annotations;
using BiblePlanner.Client.Localization;
using Microsoft.UI.Xaml;
using Microsoft.UI.Xaml.Controls;

namespace BiblePlanner.App.Annotations;

/// <summary>The days the annotations are filtered by: from one to another, or a single one.</summary>
public sealed partial class RangeDialog : RouteDialog
{
    private readonly AnnotationsPageModel _model;
    private readonly CalendarDatePicker _start;
    private readonly CalendarDatePicker _end;

    public RangeDialog(RangePickerState range, AppStrings strings, AnnotationsPageModel model)
    {
        _model = model;
        CalendarDatePicker CreatePicker(string header, DateOnly? date) => new()
        {
            Header = strings.Get(header),
            HorizontalAlignment = HorizontalAlignment.Stretch,
            Language = strings.Culture.Name,
            MaxDate = range.LatestDate.ToControl(),
            Date = date?.ToControl(),
        };
        _start = CreatePicker("windows_range_start", range.Start);
        _end = CreatePicker("windows_range_end", range.End);
        Title = strings.Get("annotations_period_section");
        PrimaryButtonText = strings.Get("annotations_apply_range");
        CloseButtonText = strings.Get("annotations_cancel");
        DefaultButton = ContentDialogButton.Primary;
        IsPrimaryButtonEnabled = range.Start is not null;
        Content = new StackPanel { Spacing = 16, Children = { _start, _end } };
        _start.DateChanged += (_, _) => IsPrimaryButtonEnabled = _start.Date is not null;
    }

    protected override Task ConfirmAsync() => _start.Date is { } start
        ? _model.ApplyRangeAsync(start.ToDate(), _end.Date?.ToDate())
        : CancelAsync();

    protected override Task CancelAsync() => _model.DismissRangeAsync();
}
