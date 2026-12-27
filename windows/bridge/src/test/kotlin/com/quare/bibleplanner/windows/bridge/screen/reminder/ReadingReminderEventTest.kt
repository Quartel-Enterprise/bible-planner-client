package com.quare.bibleplanner.windows.bridge.screen.reminder

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.datetime.LocalTime
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class ReadingReminderEventTest {
    @Test
    fun `GIVEN the JSON of every event WHEN decoding THEN gets each event with its values`() {
        // Given
        val lines = readContractLines("reading-reminder-events.jsonl")

        // When
        val events = lines.map { line -> Json.decodeFromString(ReadingReminderEvent.serializer(), line) }

        // Then
        assertEquals(
            listOf(
                ReadingReminderEvent.SetOn(isOn = true),
                ReadingReminderEvent.SetTime(time = LocalTime.parse("21:05")),
                ReadingReminderEvent.OpenSettings,
                ReadingReminderEvent.Resume,
                ReadingReminderEvent.Dismiss,
            ),
            events,
        )
    }
}
