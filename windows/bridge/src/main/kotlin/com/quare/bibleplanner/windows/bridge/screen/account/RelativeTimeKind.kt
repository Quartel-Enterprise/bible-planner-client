package com.quare.bibleplanner.windows.bridge.screen.account

import kotlinx.serialization.Serializable

@Serializable
internal enum class RelativeTimeKind {
    Now,
    MinutesAgo,
    HoursAgo,
    Today,
    Yesterday,
    Tomorrow,
    DaysAgo,
    LastWeek,
    WeeksAgo,
    LastMonth,
    MonthsAgo,
    OnDate,
}
