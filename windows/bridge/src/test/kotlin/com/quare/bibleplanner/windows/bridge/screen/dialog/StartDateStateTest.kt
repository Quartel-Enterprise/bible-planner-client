package com.quare.bibleplanner.windows.bridge.screen.dialog

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class StartDateStateTest {
    @Test
    fun `GIVEN a start date WHEN encoding it THEN writes the names the app reads`() {
        // Given
        val state = StartDateState(initialDate = "2026-12-25")

        // When
        val json = Json.encodeToString(StartDateState.serializer(), state)

        // Then
        assertEquals(readContractLines("start-date-state.json").single(), json)
    }
}
