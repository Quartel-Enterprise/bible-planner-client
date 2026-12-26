package com.quare.bibleplanner.windows.bridge.screen.account

import com.quare.bibleplanner.core.date.DateRepresentation
import com.quare.bibleplanner.core.date.RelativeTime

internal fun RelativeTime.toState(): RelativeTimeState = when (this) {
    RelativeTime.JustNow -> createState(kind = RelativeTimeKind.Now)

    is RelativeTime.MinutesAgo -> createState(
        kind = RelativeTimeKind.MinutesAgo,
        count = minutes,
    )

    is RelativeTime.HoursAgo -> createState(
        kind = RelativeTimeKind.HoursAgo,
        count = hours,
    )

    is RelativeTime.OlderThanADay -> representation.toState()
}

internal fun DateRepresentation.toState(): RelativeTimeState = when (this) {
    DateRepresentation.Today -> createState(kind = RelativeTimeKind.Today)

    DateRepresentation.Yesterday -> createState(kind = RelativeTimeKind.Yesterday)

    DateRepresentation.Tomorrow -> createState(kind = RelativeTimeKind.Tomorrow)

    is DateRepresentation.DaysAgo -> createState(
        kind = RelativeTimeKind.DaysAgo,
        count = days,
    )

    DateRepresentation.LastWeek -> createState(kind = RelativeTimeKind.LastWeek)

    is DateRepresentation.WeeksAgo -> createState(
        kind = RelativeTimeKind.WeeksAgo,
        count = weeks,
    )

    DateRepresentation.LastMonth -> createState(kind = RelativeTimeKind.LastMonth)

    is DateRepresentation.MonthsAgo -> createState(
        kind = RelativeTimeKind.MonthsAgo,
        count = months,
    )

    is DateRepresentation.Custom -> RelativeTimeState(
        kind = RelativeTimeKind.OnDate,
        count = null,
        date = date,
    )
}

private fun createState(
    kind: RelativeTimeKind,
    count: Int? = null,
): RelativeTimeState = RelativeTimeState(
    kind = kind,
    count = count,
    date = null,
)
