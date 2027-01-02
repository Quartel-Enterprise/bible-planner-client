package com.quare.bibleplanner.windows.bridge.screen.completion

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class CompletionEventTest {
    @Test
    fun `GIVEN the JSON of every event WHEN decoding THEN gets each event`() {
        // Given
        val lines = readContractLines("completion-events.jsonl")

        // When
        val events = lines.map { line -> Json.decodeFromString(CompletionEvent.serializer(), line) }

        // Then
        assertEquals(
            listOf(
                CompletionEvent.OpenStudy,
                CompletionEvent.NeverShowAgain,
                CompletionEvent.AcceptReminder,
                CompletionEvent.DeclineReminder,
                CompletionEvent.Close,
            ),
            events,
        )
    }
}
