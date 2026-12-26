package com.quare.bibleplanner.windows.bridge.screen.day

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class DayEventTest {
    @Test
    fun `GIVEN the JSON of every event WHEN decoding THEN gets each event with its values`() {
        // Given
        val lines = readContractLines("day-events.jsonl")

        // When
        val events = lines.map { line -> Json.decodeFromString(DayEvent.serializer(), line) }

        // Then
        assertEquals(
            listOf(
                DayEvent.TogglePassageRead(index = 1),
                DayEvent.ToggleDayRead,
                DayEvent.EditDate,
                DayEvent.DismissDate,
                DayEvent.SaveDate(
                    date = LocalDate(
                        year = 2026,
                        month = Month.DECEMBER,
                        day = 26,
                    ),
                    hour = 7,
                    minute = 5,
                ),
                DayEvent.ChangeNotes("A note"),
                DayEvent.FocusNotes,
                DayEvent.ClearNotes,
                DayEvent.Back,
                DayEvent.OpenPassage(index = 1),
                DayEvent.AskAi,
            ),
            events,
        )
    }
}
