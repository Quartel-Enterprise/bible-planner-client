using BiblePlanner.Client.App;

namespace BiblePlanner.Client.Account;

/// <summary>How long ago something was, like "3 min ago" or "Yesterday".</summary>
internal static class RelativeTimeTexts
{
    public static string Of(RelativeTimeState time, AppTexts texts)
    {
        var strings = texts.Strings;
        var count = time.Count ?? 0;
        return time.Kind switch
        {
            RelativeTimeKind.Now => strings.Get("date_active_now"),
            RelativeTimeKind.MinutesAgo => strings.GetPlural("date_minutes_ago", count),
            RelativeTimeKind.HoursAgo => strings.GetPlural("date_hours_ago", count),
            RelativeTimeKind.Today => strings.Get("date_today"),
            RelativeTimeKind.Yesterday => strings.Get("date_yesterday"),
            RelativeTimeKind.Tomorrow => strings.Get("date_tomorrow"),
            RelativeTimeKind.DaysAgo => strings.GetPlural("date_days_ago", count),
            RelativeTimeKind.LastWeek => strings.Get("date_last_week"),
            RelativeTimeKind.WeeksAgo => strings.GetPlural("date_weeks_ago", count),
            RelativeTimeKind.LastMonth => strings.Get("date_last_month"),
            RelativeTimeKind.MonthsAgo => strings.GetPlural("date_months_ago", count),
            _ => time.Date is { } date ? texts.DateWithYear(date) : "",
        };
    }
}
