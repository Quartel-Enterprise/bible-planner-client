package com.quare.bibleplanner.feature.chat.presentation.mapper

import com.quare.bibleplanner.core.model.aicontent.AiContentSource
import com.quare.bibleplanner.core.model.route.ReportAiContentNavRoute
import com.quare.bibleplanner.feature.chat.presentation.model.ChatMessageUiModel
import com.quare.bibleplanner.feature.chat.presentation.model.ChatUiState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class ChatReportRouteMapperTest {
    private val answer = ChatMessageUiModel(
        id = "answer",
        text = "Caim matou Abel por inveja.\n\nDeus o avisou antes.",
        quotes = emptyList(),
        isFromUser = false,
        isStreaming = false,
        isFailed = false,
        isReported = false,
    )
    private val otherAnswer = answer.copy(
        id = "other-answer",
        text = "Sete era filho de Adão.",
    )
    private lateinit var state: ChatUiState

    @Test
    fun `GIVEN answers about a reading WHEN reporting one THEN the route has its whole text and the reading`() {
        // Given
        prepareScenario(messages = listOf(otherAnswer, answer))

        // When
        val route = state.toReportRouteOrNull(answer.id)

        // Then
        assertEquals(
            expected = ReportAiContentNavRoute(
                source = AiContentSource.CHAT,
                reference = "Gênesis 4-7",
                content = "Caim matou Abel por inveja.\n\nDeus o avisou antes.",
            ),
            actual = route,
        )
    }

    @Test
    fun `GIVEN a chat about no reading WHEN reporting an answer THEN the route has no reference`() {
        // Given
        prepareScenario(
            messages = listOf(answer),
            contextLabel = null,
        )

        // When
        val route = state.toReportRouteOrNull(answer.id)

        // Then
        assertEquals(
            expected = ReportAiContentNavRoute(
                source = AiContentSource.CHAT,
                reference = null,
                content = answer.text,
            ),
            actual = route,
        )
    }

    @Test
    fun `GIVEN an answer already reported WHEN reporting it THEN there is no route`() {
        // Given
        prepareScenario(messages = listOf(answer.copy(isReported = true)))

        // When
        val route = state.toReportRouteOrNull(answer.id)

        // Then
        assertNull(route)
    }

    @Test
    fun `GIVEN a message that cannot be reported WHEN reporting it THEN there is no route`() {
        // Given
        prepareScenario(messages = listOf(answer.copy(isFromUser = true)))

        // When
        val route = state.toReportRouteOrNull(answer.id)

        // Then
        assertNull(route)
    }

    @Test
    fun `GIVEN a message that does not exist WHEN reporting it THEN there is no route`() {
        // Given
        prepareScenario(messages = listOf(answer))

        // When
        val route = state.toReportRouteOrNull("missing")

        // Then
        assertNull(route)
    }

    private fun prepareScenario(
        messages: List<ChatMessageUiModel>,
        contextLabel: String? = "Gênesis 4-7",
    ) {
        state = createEmptyChatUiState().copy(
            messages = messages,
            contextLabel = contextLabel,
        )
    }
}
