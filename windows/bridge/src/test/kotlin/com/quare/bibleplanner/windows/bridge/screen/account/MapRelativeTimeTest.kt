package com.quare.bibleplanner.windows.bridge.screen.account

import com.quare.bibleplanner.core.date.DateRepresentation
import com.quare.bibleplanner.core.date.RelativeTime
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

internal class MapRelativeTimeTest {
    private val date = LocalDate.parse("2026-12-01")

    @Test
    fun `GIVEN every date WHEN mapping it THEN has its kind with its amount or its day`() {
        // Given
        val dates = listOf(
            DateRepresentation.Today,
            DateRepresentation.Yesterday,
            DateRepresentation.Tomorrow,
            DateRepresentation.DaysAgo(3),
            DateRepresentation.LastWeek,
            DateRepresentation.WeeksAgo(2),
            DateRepresentation.LastMonth,
            DateRepresentation.MonthsAgo(5),
            DateRepresentation.Custom(date),
        )

        // When
        val states = dates.map { representation -> representation.toState() }

        // Then
        assertEquals(
            listOf(
                state(RelativeTimeKind.Today),
                state(RelativeTimeKind.Yesterday),
                state(RelativeTimeKind.Tomorrow),
                state(
                    kind = RelativeTimeKind.DaysAgo,
                    count = 3,
                ),
                state(RelativeTimeKind.LastWeek),
                state(
                    kind = RelativeTimeKind.WeeksAgo,
                    count = 2,
                ),
                state(RelativeTimeKind.LastMonth),
                state(
                    kind = RelativeTimeKind.MonthsAgo,
                    count = 5,
                ),
                state(
                    kind = RelativeTimeKind.OnDate,
                    date = date,
                ),
            ),
            states,
        )
    }

    @Test
    fun `GIVEN a time within the last day WHEN mapping it THEN has its minutes or its hours`() {
        // Given
        val times = listOf(
            RelativeTime.JustNow,
            RelativeTime.MinutesAgo(4),
            RelativeTime.HoursAgo(6),
        )

        // When
        val states = times.map { time -> time.toState() }

        // Then
        assertEquals(
            listOf(
                state(RelativeTimeKind.Now),
                state(
                    kind = RelativeTimeKind.MinutesAgo,
                    count = 4,
                ),
                state(
                    kind = RelativeTimeKind.HoursAgo,
                    count = 6,
                ),
            ),
            states,
        )
    }

    @Test
    fun `GIVEN a time older than a day WHEN mapping it THEN is its date`() {
        // Given
        val times = listOf(
            RelativeTime.OlderThanADay(DateRepresentation.Yesterday),
            RelativeTime.OlderThanADay(DateRepresentation.Custom(date)),
        )

        // When
        val states = times.map { time -> time.toState() }

        // Then
        assertEquals(
            listOf(
                state(RelativeTimeKind.Yesterday),
                state(
                    kind = RelativeTimeKind.OnDate,
                    date = date,
                ),
            ),
            states,
        )
    }

    private fun state(
        kind: RelativeTimeKind,
        count: Int? = null,
        date: LocalDate? = null,
    ): RelativeTimeState = RelativeTimeState(
        kind = kind,
        count = count,
        date = date,
    )
}
