package com.quare.bibleplanner.windows.bridge.screen.readingplan

import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

internal class ReadingPlanEventTest {
    @Test
    fun `GIVEN the JSON of every event WHEN decoding THEN gets each event with its values`() {
        // Given
        val lines = readContractLines("reading-plan-events.jsonl")

        // When
        val events = lines.map(::decode)

        // Then
        assertEquals(
            listOf(
                ReadingPlanEvent.SelectPlan(ReadingPlanType.BOOKS),
                ReadingPlanEvent.SelectPlan(ReadingPlanType.CHRONOLOGICAL),
                ReadingPlanEvent.ToggleWeek(weekNumber = 3),
                ReadingPlanEvent.ToggleDayRead(
                    weekNumber = 1,
                    dayNumber = 2,
                ),
                ReadingPlanEvent.ToggleUpcoming,
                ReadingPlanEvent.ToggleCompleted,
                ReadingPlanEvent.SkipToToday,
                ReadingPlanEvent.ScrollToWeekCompleted,
                ReadingPlanEvent.FlashCompleted,
                ReadingPlanEvent.OpenDay(
                    weekNumber = 1,
                    dayNumber = 2,
                ),
                ReadingPlanEvent.OpenOptions,
                ReadingPlanEvent.DismissOptions,
                ReadingPlanEvent.EditStartDate,
                ReadingPlanEvent.DeleteProgress,
                ReadingPlanEvent.ResumeReading(
                    weekNumber = 1,
                    dayNumber = 2,
                ),
            ),
            events,
        )
    }

    @Test
    fun `GIVEN a plan that does not exist WHEN decoding THEN it is refused`() {
        // Given
        val line = """{"type":"selectPlan","plan":"books"}"""

        // When
        val result = runCatching { decode(line) }

        // Then
        assertIs<SerializationException>(result.exceptionOrNull())
    }

    private fun decode(line: String): ReadingPlanEvent = Json.decodeFromString(ReadingPlanEvent.serializer(), line)
}
