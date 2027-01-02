package com.quare.bibleplanner.windows.bridge.screen.chat

import com.quare.bibleplanner.feature.chat.presentation.model.ChatInputMode
import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import com.quare.bibleplanner.windows.bridge.screen.account.RelativeTimeKind
import com.quare.bibleplanner.windows.bridge.screen.account.RelativeTimeState
import com.quare.bibleplanner.windows.bridge.screen.connection.ConnectionCause
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class ChatStateTest {
    @Test
    fun `GIVEN a conversation and the history WHEN encoding them THEN writes the names the app reads`() {
        // Given
        val state = ChatState(
            conversationId = "c1",
            contextLabel = "Genesis 1-3",
            messages = listOf(
                ChatMessageState(
                    id = "m1",
                    text = "A question",
                    quotes = emptyList(),
                    isFromUser = true,
                    isStreaming = false,
                    isFailed = false,
                ),
                ChatMessageState(
                    id = "m2",
                    text = "It says In the beginning",
                    quotes = listOf(
                        ChatQuoteState(
                            start = 8,
                            end = 24,
                        ),
                    ),
                    isFromUser = false,
                    isStreaming = true,
                    isFailed = true,
                ),
            ),
            pendingQuestion = "Another question",
            suggestions = listOf("A suggestion"),
            input = "A draft",
            inputMode = ChatInputMode.COOLDOWN,
            cooldownSeconds = 12,
            remainingFree = 3,
            isThinking = true,
            isAnswering = true,
            failure = ChatFailure.RateLimited,
            query = "gen",
            hasConversations = true,
            conversationGroups = listOf(
                ConversationGroupState(
                    kind = ConversationGroupKind.Today,
                    month = null,
                    year = null,
                    conversations = listOf(
                        ConversationState(
                            id = "c1",
                            title = "A title",
                            preview = "A preview",
                            lastActive = RelativeTimeState(
                                kind = RelativeTimeKind.HoursAgo,
                                count = 2,
                                date = null,
                            ),
                            isActive = true,
                        ),
                    ),
                ),
                ConversationGroupState(
                    kind = ConversationGroupKind.Month,
                    month = 11,
                    year = 2025,
                    conversations = listOf(
                        ConversationState(
                            id = "c2",
                            title = "Another title",
                            preview = null,
                            lastActive = RelativeTimeState(
                                kind = RelativeTimeKind.OnDate,
                                count = null,
                                date = LocalDate.parse("2025-11-05"),
                            ),
                            isActive = false,
                        ),
                    ),
                ),
            ),
            failureCause = ConnectionCause.SlowNetwork,
        )

        // When
        val json = Json.encodeToString(ChatState.serializer(), state)

        // Then
        assertEquals(readContractLines("chat-state.json").single(), json)
    }
}
