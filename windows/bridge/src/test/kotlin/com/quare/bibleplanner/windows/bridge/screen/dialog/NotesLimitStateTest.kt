package com.quare.bibleplanner.windows.bridge.screen.dialog

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class NotesLimitStateTest {
    @Test
    fun `GIVEN the limit of free notes WHEN encoding it THEN writes the names the app reads`() {
        // Given
        val state = NotesLimitState(
            maxFreeNotesAmount = 3,
            type = "DAY",
        )

        // When
        val json = Json.encodeToString(NotesLimitState.serializer(), state)

        // Then
        assertEquals(readContractLines("notes-limit-state.json").single(), json)
    }
}
