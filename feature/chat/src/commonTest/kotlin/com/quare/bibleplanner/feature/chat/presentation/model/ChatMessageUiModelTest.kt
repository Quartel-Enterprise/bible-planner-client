package com.quare.bibleplanner.feature.chat.presentation.model

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

internal class ChatMessageUiModelTest {
    private val answer = ChatMessageUiModel(
        id = "answer",
        text = "Caim matou Abel por inveja.",
        quotes = emptyList(),
        isFromUser = false,
        isStreaming = false,
        isFailed = false,
        isReported = false,
    )

    @Test
    fun `GIVEN a whole answer of the AI WHEN asking if it can be reported THEN it can`() {
        // Given
        val message = answer

        // When
        val canBeReported = message.canBeReported

        // Then
        assertTrue(canBeReported)
    }

    @Test
    fun `GIVEN a message of the person WHEN asking if it can be reported THEN it cannot`() {
        // Given
        val message = answer.copy(isFromUser = true)

        // When
        val canBeReported = message.canBeReported

        // Then
        assertFalse(canBeReported)
    }

    @Test
    fun `GIVEN an answer still streaming WHEN asking if it can be reported THEN it cannot`() {
        // Given
        val message = answer.copy(isStreaming = true)

        // When
        val canBeReported = message.canBeReported

        // Then
        assertFalse(canBeReported)
    }

    @Test
    fun `GIVEN a failed answer WHEN asking if it can be reported THEN it cannot`() {
        // Given
        val message = answer.copy(isFailed = true)

        // When
        val canBeReported = message.canBeReported

        // Then
        assertFalse(canBeReported)
    }
}
