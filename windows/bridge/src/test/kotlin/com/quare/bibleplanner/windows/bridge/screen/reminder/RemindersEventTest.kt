package com.quare.bibleplanner.windows.bridge.screen.reminder

import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class RemindersEventTest {
    @Test
    fun `GIVEN the JSON of every event WHEN decoding THEN gets each event with its values`() {
        // Given
        val lines = readContractLines("reminders-events.jsonl")

        // When
        val events = lines.map { line -> Json.decodeFromString(RemindersEvent.serializer(), line) }

        // Then
        assertEquals(
            listOf(
                RemindersEvent.SetAllowed(isAllowed = true),
                RemindersEvent.OpenDay(
                    plan = ReadingPlanType.BOOKS,
                    weekNumber = 1,
                    dayNumber = 3,
                ),
                RemindersEvent.MarkRead(
                    plan = ReadingPlanType.BOOKS,
                    weekNumber = 1,
                    dayNumber = 3,
                ),
                RemindersEvent.Snooze(
                    plan = ReadingPlanType.BOOKS,
                    weekNumber = 1,
                    dayNumber = 3,
                ),
            ),
            events,
        )
    }
}
