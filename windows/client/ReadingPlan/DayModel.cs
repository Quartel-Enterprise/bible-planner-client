using BiblePlanner.Client.App;

namespace BiblePlanner.Client.ReadingPlan;

public sealed class DayModel(int weekNumber, int number) : Observable
{
    private string _title = "";
    private string _reading = "";
    private string _dayOfMonth = "";
    private string _month = "";
    private string _badge = "";
    private string _checkName = "";
    private string _openName = "";
    private bool _isRead;
    private bool _isActive;
    private bool _isNext;
    private bool _isFlashing;

    public int WeekNumber { get; } = weekNumber;
    public int Number { get; } = number;
    public string Title { get => _title; private set => Set(ref _title, value); }
    public string Reading { get => _reading; private set => Set(ref _reading, value); }
    public string DayOfMonth { get => _dayOfMonth; private set => Set(ref _dayOfMonth, value); }
    public string Month { get => _month; private set => Set(ref _month, value); }

    /// <summary>"Today", "Overdue" or empty.</summary>
    public string Badge { get => _badge; private set => Set(ref _badge, value); }

    /// <summary>What a screen reader says for the row that opens the day.</summary>
    public string OpenName { get => _openName; private set => Set(ref _openName, value); }

    /// <summary>What a screen reader says for the checkbox.</summary>
    public string CheckName { get => _checkName; private set => Set(ref _checkName, value); }

    public bool IsRead { get => _isRead; private set => Set(ref _isRead, value); }
    public bool IsActive { get => _isActive; private set => Set(ref _isActive, value); }

    /// <summary>The day to read next, or today's, while it is unread.</summary>
    public bool IsNext { get => _isNext; private set => Set(ref _isNext, value); }

    public bool IsFlashing { get => _isFlashing; private set => Set(ref _isFlashing, value); }

    internal void Update(DayState day, int flashTarget, AppTexts texts)
    {
        var (strings, culture) = (texts.Strings, texts.Strings.Culture);
        Title = strings.Get("reading_plan_day_number", day.GlobalIndex);
        Reading = texts.Reading(day.Passages);
        DayOfMonth = day.PlannedReadDate?.ToString("%d", culture) ?? "";
        Month = day.PlannedReadDate?.ToString(day.ShouldShowYear ? "MMM yyyy" : "MMM", culture) ?? "";
        Badge = day switch
        {
            { IsToday: true, IsRead: false } => strings.Get("reading_plan_today_badge"),
            { IsOverdue: true } => strings.Get("reading_plan_chip_overdue"),
            _ => "",
        };
        CheckName = $"{strings.Get("reading_plan_day_read", day.GlobalIndex)}, {Reading}";
        OpenName = string.Join(", ", new[] { Title, Badge, Reading }.Where(text => text != ""));
        IsRead = day.IsRead;
        IsActive = day.IsActive;
        IsNext = day is { IsAccented: true, IsRead: false };
        IsFlashing = flashTarget != 0 && day.GlobalIndex == flashTarget;
    }
}
