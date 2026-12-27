package com.quare.bibleplanner.windows.bridge.screen.reminder

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.datetime.LocalTime
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class ReadingReminderStateTest {
    @Test
    fun `GIVEN a reminder that is on WHEN encoding it THEN writes the names the app reads`() {
        // Given
        val state = ReadingReminderState(
            isOn = true,
            time = LocalTime.parse("08:30"),
            isBlocked = false,
        )

        // When
        val json = Json.encodeToString(ReadingReminderState.serializer(), state)

        // Then
        assertEquals(readContractLines("reading-reminder-state.json").single(), json)
    }
}
