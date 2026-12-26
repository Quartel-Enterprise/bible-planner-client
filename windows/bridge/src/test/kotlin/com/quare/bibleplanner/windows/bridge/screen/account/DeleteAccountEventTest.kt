package com.quare.bibleplanner.windows.bridge.screen.account

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class DeleteAccountEventTest {
    @Test
    fun `GIVEN the JSON of every event WHEN decoding THEN gets each event with its values`() {
        // Given
        val lines = readContractLines("delete-account-events.jsonl")

        // When
        val events = lines.map { line -> Json.decodeFromString(DeleteAccountEvent.serializer(), line) }

        // Then
        assertEquals(
            listOf<DeleteAccountEvent>(
                DeleteAccountEvent.ChangeText(text = "DELETE"),
                DeleteAccountEvent.Confirm,
                DeleteAccountEvent.Cancel,
            ),
            events,
        )
    }
}
