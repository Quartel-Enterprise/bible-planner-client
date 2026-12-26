package com.quare.bibleplanner.windows.bridge.screen.chat

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class ChatActionTest {
    @Test
    fun `GIVEN every action WHEN encoding THEN writes the lines the app reads`() {
        // Given
        val actions = listOf<ChatAction>(ChatAction.ScrollToEnd)

        // When
        val lines = actions.map { action -> Json.encodeToString(ChatAction.serializer(), action) }

        // Then
        assertEquals(readContractLines("chat-actions.jsonl"), lines)
    }
}
