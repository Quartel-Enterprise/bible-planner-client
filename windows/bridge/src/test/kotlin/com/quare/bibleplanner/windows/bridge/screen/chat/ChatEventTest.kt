package com.quare.bibleplanner.windows.bridge.screen.chat

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class ChatEventTest {
    @Test
    fun `GIVEN the JSON of every event WHEN decoding THEN gets each event with its values`() {
        // Given
        val lines = readContractLines("chat-events.jsonl")

        // When
        val events = lines.map { line -> Json.decodeFromString(ChatEvent.serializer(), line) }

        // Then
        assertEquals(
            listOf(
                ChatEvent.ChangeInput(text = "A draft"),
                ChatEvent.Send(text = "A question"),
                ChatEvent.AskSuggestion(text = "A suggestion"),
                ChatEvent.Retry,
                ChatEvent.Subscribe,
                ChatEvent.OpenHistory,
                ChatEvent.Search(query = "gen"),
                ChatEvent.StartConversation,
                ChatEvent.OpenConversation(id = "c1"),
                ChatEvent.RenameConversation(
                    id = "c1",
                    title = "A title",
                ),
                ChatEvent.DeleteConversation(id = "c1"),
                ChatEvent.Back,
            ),
            events,
        )
    }
}
