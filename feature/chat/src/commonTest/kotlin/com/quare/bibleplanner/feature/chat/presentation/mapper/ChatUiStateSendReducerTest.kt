package com.quare.bibleplanner.feature.chat.presentation.mapper

import com.quare.bibleplanner.feature.chat.domain.model.ChatSendFailureModel
import com.quare.bibleplanner.feature.chat.domain.model.ChatSendModel
import com.quare.bibleplanner.feature.chat.domain.model.ChatSendRequestModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

internal class ChatUiStateSendReducerTest {
    @Test
    fun `GIVEN an accepted answer of this thread WHEN it streams THEN the question is no longer pending`() {
        // Given
        val send = send(
            isAccepted = true,
            isStreaming = true,
            failure = null,
        )

        // When
        val state = createEmptyChatUiState().applySend(
            send = send,
            isOfThisThread = true,
        )

        // Then
        assertNull(state.pendingQuestion)
        assertTrue(state.isAnswering)
    }

    @Test
    fun `GIVEN an accepted answer that dies WHEN showing it THEN the generic failure is left to the thread`() {
        // Given
        val send = send(
            isAccepted = true,
            isStreaming = false,
            failure = ChatSendFailureModel.Generic,
        )

        // When
        val state = createEmptyChatUiState().applySend(
            send = send,
            isOfThisThread = true,
        )

        // Then
        assertNull(state.failure)
        assertTrue(!state.isAnswering)
    }

    @Test
    fun `GIVEN a question refused before being accepted WHEN showing it THEN its failure replaces the question`() {
        // Given
        val send = send(
            isAccepted = false,
            isStreaming = false,
            failure = ChatSendFailureModel.Generic,
        )

        // When
        val state = createEmptyChatUiState().applySend(
            send = send,
            isOfThisThread = true,
        )

        // Then
        assertNull(state.pendingQuestion)
        assertEquals(
            expected = ChatSendFailureModel.Generic,
            actual = state.failure,
        )
    }

    @Test
    fun `GIVEN a question of another thread WHEN it streams THEN only answering is shown`() {
        // Given
        val send = send(
            isAccepted = false,
            isStreaming = true,
            failure = null,
        )

        // When
        val state = createEmptyChatUiState().applySend(
            send = send,
            isOfThisThread = false,
        )

        // Then
        assertEquals(
            expected = createEmptyChatUiState().copy(isAnswering = true),
            actual = state,
        )
    }

    private fun send(
        isAccepted: Boolean,
        isStreaming: Boolean,
        failure: ChatSendFailureModel?,
    ): ChatSendModel = ChatSendModel(
        request = ChatSendRequestModel(
            conversationId = "conversation-1",
            message = "Por que Caim matou Abel?",
            context = null,
        ),
        conversationId = "conversation-1",
        isAccepted = isAccepted,
        isStreaming = isStreaming,
        failure = failure,
    )
}
