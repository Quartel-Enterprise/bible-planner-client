package com.quare.bibleplanner.windows.bridge.screen.preferences

import com.quare.bibleplanner.core.preferences.studysuggestion.domain.model.StudySuggestionMode
import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class StudySuggestionEventTest {
    @Test
    fun `GIVEN the JSON of every event WHEN decoding THEN gets each event with its values`() {
        // Given
        val lines = readContractLines("study-suggestion-events.jsonl")

        // When
        val events = lines.map { line -> Json.decodeFromString(StudySuggestionEvent.serializer(), line) }

        // Then
        assertEquals(
            listOf(
                StudySuggestionEvent.SetEnabled(isOn = false),
                StudySuggestionEvent.Select(mode = StudySuggestionMode.DIALOG),
                StudySuggestionEvent.SetSync(isOn = true),
                StudySuggestionEvent.Dismiss,
            ),
            events,
        )
    }
}
