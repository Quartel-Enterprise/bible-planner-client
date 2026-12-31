package com.quare.bibleplanner.windows.bridge.screen.preferences

import com.quare.bibleplanner.core.model.theme.ContrastType
import com.quare.bibleplanner.core.model.theme.Theme
import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class ThemeEventTest {
    @Test
    fun `GIVEN the JSON of every event WHEN decoding THEN gets each event with its values`() {
        // Given
        val lines = readContractLines("theme-events.jsonl")

        // When
        val events = lines.map { line -> Json.decodeFromString(ThemeEvent.serializer(), line) }

        // Then
        assertEquals(
            listOf(
                ThemeEvent.Select(theme = Theme.SYSTEM),
                ThemeEvent.SetSync(isOn = true),
                ThemeEvent.Dismiss,
                ThemeEvent.SelectContrast(contrast = ContrastType.High),
                ThemeEvent.SetCoverAnimations(isOn = false),
            ),
            events,
        )
    }
}
