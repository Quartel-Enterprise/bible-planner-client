package com.quare.bibleplanner.windows.bridge.screen.reminder

import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import com.quare.bibleplanner.windows.bridge.screen.readingplan.PassageState
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class RemindersStateTest {
    @Test
    fun `GIVEN a planned day and the unread dates WHEN encoding them THEN writes the names the app reads`() {
        // Given
        val state = RemindersState(
            time = LocalTime.parse("08:30"),
            planned = listOf(
                PlannedReminderState(
                    date = LocalDate.parse("2026-12-27"),
                    plan = ReadingPlanType.BOOKS,
                    weekNumber = 1,
                    dayNumber = 3,
                    passages = listOf(
                        PassageState(
                            bookId = "GEN",
                            chapterRanges = "7-9",
                        ),
                    ),
                    dayIndex = 3,
                    dayCount = 364,
                    message = ReminderMessageKind.KEEP_STREAK,
                    streakDays = 2,
                ),
            ),
            snoozed = SnoozedReminderState(
                until = LocalDateTime.parse("2026-12-26T09:30:15"),
                reminder = PlannedReminderState(
                    date = LocalDate.parse("2026-12-26"),
                    plan = ReadingPlanType.BOOKS,
                    weekNumber = 1,
                    dayNumber = 2,
                    passages = listOf(
                        PassageState(
                            bookId = "GEN",
                            chapterRanges = "4-6",
                        ),
                    ),
                    dayIndex = 2,
                    dayCount = 364,
                    message = ReminderMessageKind.TODAY,
                    streakDays = null,
                ),
            ),
            unreadDates = listOf(
                LocalDate.parse("2026-12-26"),
                LocalDate.parse("2026-12-27"),
            ),
        )

        // When
        val json = Json.encodeToString(RemindersState.serializer(), state)

        // Then
        assertEquals(readContractLines("reminders-state.json").single(), json)
    }
}
