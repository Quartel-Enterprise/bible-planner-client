package com.quare.bibleplanner.windows.bridge.screen.completion

import com.quare.bibleplanner.core.model.plan.DayTimingState
import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class CompletionStateTest {
    @Test
    fun `GIVEN a completed day WHEN encoding it THEN writes the names the app reads`() {
        // Given
        val state = CompletionState(
            day = CompletedDayState(
                timing = DayTimingState.OVERDUE,
                plannedReadDate = LocalDate.parse("2026-12-25"),
                reading = "Genesis 1-3",
                chapterCount = 3,
                study = CompletedStudyState(
                    kind = CompletedStudyKind.Free,
                    remainingFree = 2,
                    freeLimit = 3,
                ),
                reminderOffer = ReminderOfferState(
                    kind = ReminderOfferKind.Offered,
                    time = LocalTime.parse("07:00"),
                ),
            ),
        )

        // When
        val json = Json.encodeToString(CompletionState.serializer(), state)

        // Then
        assertEquals(readContractLines("completion-state.json").single(), json)
    }
}
