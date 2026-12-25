package com.quare.bibleplanner.windows.bridge.screen.readingplan

import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

internal class ReadingPlanEventTest {
    @Test
    fun `GIVEN the JSON of every event WHEN decoding THEN gets each event with its values`() {
        // Given
        val lines = listOf(
            """{"type":"selectPlan","plan":"BOOKS"}""",
            """{"type":"selectPlan","plan":"CHRONOLOGICAL"}""",
            """{"type":"toggleWeek","weekNumber":3}""",
            """{"type":"toggleDayRead","weekNumber":1,"dayNumber":2}""",
            """{"type":"toggleUpcoming"}""",
            """{"type":"toggleCompleted"}""",
            """{"type":"scrollToWeekCompleted"}""",
            """{"type":"flashCompleted"}""",
        )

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
                ReadingPlanEvent.ScrollToWeekCompleted,
                ReadingPlanEvent.FlashCompleted,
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
