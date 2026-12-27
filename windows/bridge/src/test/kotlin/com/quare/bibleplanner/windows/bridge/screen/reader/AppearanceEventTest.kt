package com.quare.bibleplanner.windows.bridge.screen.reader

import com.quare.bibleplanner.core.model.font.ReaderFont
import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class AppearanceEventTest {
    @Test
    fun `GIVEN the JSON of every event WHEN decoding THEN gets each event with its values`() {
        // Given
        val lines = readContractLines("reader-appearance-events.jsonl")

        // When
        val events = lines.map { line -> Json.decodeFromString(AppearanceEvent.serializer(), line) }

        // Then
        assertEquals(
            listOf(
                AppearanceEvent.ChangeFontSize(fontSize = 18.5f),
                AppearanceEvent.CommitFontSize(fontSize = 18.5f),
                AppearanceEvent.SelectFont(ReaderFont.NUNITO),
                AppearanceEvent.SetVerticalReading(isEnabled = true),
                AppearanceEvent.Dismiss,
                AppearanceEvent.SetNoteIcon(isEnabled = true),
                AppearanceEvent.SetRuler(isEnabled = true),
            ),
            events,
        )
    }
}
