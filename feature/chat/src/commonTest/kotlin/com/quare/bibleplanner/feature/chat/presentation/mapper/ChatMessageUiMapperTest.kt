package com.quare.bibleplanner.feature.chat.presentation.mapper

import com.quare.bibleplanner.feature.chat.domain.model.ChatMessageModel
import com.quare.bibleplanner.feature.chat.domain.model.ChatQuoteModel
import com.quare.bibleplanner.feature.chat.domain.model.ChatRoleModel
import com.quare.bibleplanner.feature.chat.presentation.model.ChatMessageUiModel
import com.quare.bibleplanner.feature.chat.presentation.model.ChatQuoteUiModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant

internal class ChatMessageUiMapperTest {
    private val createdAt = Instant.parse("2026-08-06T15:00:00Z")

    private val answerText = "Deus avisou Caim: “o pecado jaz à porta” (Gênesis 4:7)."

    private val mapper = ChatMessageUiMapper()

    @Test
    fun `GIVEN an answer with no text yet WHEN mapping THEN it becomes the thinking state`() {
        // Given
        val messages = listOf(
            message(
                id = "question",
                role = ChatRoleModel.USER,
                content = "Por que Caim matou Abel?",
            ),
            message(
                id = "answer",
                role = ChatRoleModel.ASSISTANT,
                content = "",
                isStreaming = true,
            ),
        )

        // When
        val mapped = mapUnreported(messages)

        // Then
        assertEquals(listOf("question"), mapped.map { it.id })
        assertTrue(mapper.isThinking(messages))
    }

    @Test
    fun `GIVEN an answer being written WHEN mapping THEN it is shown as a streaming bubble`() {
        // Given
        val messages = listOf(
            message(
                id = "answer",
                role = ChatRoleModel.ASSISTANT,
                content = "Caim matou",
                isStreaming = true,
            ),
        )

        // When
        val mapped = mapUnreported(messages).single()

        // Then
        assertEquals("Caim matou", mapped.text)
        assertFalse(mapped.isFromUser)
        assertTrue(mapped.isStreaming)
        assertFalse(mapper.isThinking(messages))
    }

    @Test
    fun `GIVEN a repeated id WHEN mapping THEN the list stays safe for a lazy list`() {
        // Given
        val messages = listOf(
            message(
                id = "answer",
                role = ChatRoleModel.ASSISTANT,
                content = "Caim matou Abel por inveja.",
            ),
            message(
                id = "answer",
                role = ChatRoleModel.ASSISTANT,
                content = "Caim matou",
                isStreaming = true,
            ),
        )

        // When
        val mapped = mapUnreported(messages)

        // Then
        assertEquals(listOf("answer"), mapped.map { it.id })
    }

    @Test
    fun `GIVEN an answer the server marked failed WHEN mapping THEN it survives to be shown`() {
        // Given
        val messages = listOf(
            message(
                id = "answer",
                role = ChatRoleModel.ASSISTANT,
                content = "",
                isFailed = true,
            ),
        )

        // When
        val mapped = mapUnreported(messages).single()

        // Then
        assertTrue(mapped.isFailed)
        assertTrue(!mapper.isThinking(messages))
    }

    @Test
    fun `GIVEN an answer without quotes WHEN mapping THEN it has no ranges`() {
        // Given
        val quotes = emptyList<ChatQuoteModel>()

        // When
        val mapped = mapUnreported(listOf(answer(quotes))).single()

        // Then
        assertEquals(
            expected = emptyList(),
            actual = mapped.quotes,
        )
    }

    @Test
    fun `GIVEN an answer that quotes Scripture WHEN mapping THEN the range of the quote is kept`() {
        // Given
        val quotes = listOf(
            quote(
                start = 19,
                end = 39,
            ),
        )

        // When
        val mapped = mapUnreported(listOf(answer(quotes))).single()

        // Then
        assertEquals(
            expected = listOf(
                ChatQuoteUiModel(
                    start = 19,
                    end = 39,
                ),
            ),
            actual = mapped.quotes,
        )
    }

    @Test
    fun `GIVEN quotes out of order WHEN mapping THEN the ranges come sorted by start`() {
        // Given
        val quotes = listOf(
            quote(
                start = 41,
                end = 52,
            ),
            quote(
                start = 19,
                end = 39,
            ),
            quote(
                start = 0,
                end = 4,
            ),
        )

        // When
        val mapped = mapUnreported(listOf(answer(quotes))).single()

        // Then
        assertEquals(
            expected = listOf(
                ChatQuoteUiModel(
                    start = 0,
                    end = 4,
                ),
                ChatQuoteUiModel(
                    start = 19,
                    end = 39,
                ),
                ChatQuoteUiModel(
                    start = 41,
                    end = 52,
                ),
            ),
            actual = mapped.quotes,
        )
    }

    @Test
    fun `GIVEN a quote that ends where the text ends WHEN mapping THEN it is kept`() {
        // Given
        val quotes = listOf(
            quote(
                start = 41,
                end = 55,
            ),
        )

        // When
        val mapped = mapUnreported(listOf(answer(quotes))).single()

        // Then
        assertEquals(
            expected = listOf(
                ChatQuoteUiModel(
                    start = 41,
                    end = 55,
                ),
            ),
            actual = mapped.quotes,
        )
    }

    @Test
    fun `GIVEN a quote that covers the whole text WHEN mapping THEN it is kept`() {
        // Given
        val quotes = listOf(
            quote(
                start = 0,
                end = 55,
            ),
        )

        // When
        val mapped = mapUnreported(listOf(answer(quotes))).single()

        // Then
        assertEquals(
            expected = listOf(
                ChatQuoteUiModel(
                    start = 0,
                    end = 55,
                ),
            ),
            actual = mapped.quotes,
        )
    }

    @Test
    fun `GIVEN a quote that ends where the next one starts WHEN mapping THEN both are kept`() {
        // Given
        val quotes = listOf(
            quote(
                start = 19,
                end = 39,
            ),
            quote(
                start = 39,
                end = 52,
            ),
        )

        // When
        val mapped = mapUnreported(listOf(answer(quotes))).single()

        // Then
        assertEquals(
            expected = listOf(
                ChatQuoteUiModel(
                    start = 19,
                    end = 39,
                ),
                ChatQuoteUiModel(
                    start = 39,
                    end = 52,
                ),
            ),
            actual = mapped.quotes,
        )
    }

    @Test
    fun `GIVEN a quote with a negative start WHEN mapping THEN only that one is dropped`() {
        // Given
        val quotes = listOf(
            quote(
                start = -1,
                end = 4,
            ),
            quote(
                start = 19,
                end = 39,
            ),
        )

        // When
        val mapped = mapUnreported(listOf(answer(quotes))).single()

        // Then
        assertEquals(
            expected = listOf(
                ChatQuoteUiModel(
                    start = 19,
                    end = 39,
                ),
            ),
            actual = mapped.quotes,
        )
    }

    @Test
    fun `GIVEN a quote that ends beyond the text WHEN mapping THEN only that one is dropped`() {
        // Given
        val quotes = listOf(
            quote(
                start = 19,
                end = 39,
            ),
            quote(
                start = 41,
                end = 56,
            ),
        )

        // When
        val mapped = mapUnreported(listOf(answer(quotes))).single()

        // Then
        assertEquals(
            expected = listOf(
                ChatQuoteUiModel(
                    start = 19,
                    end = 39,
                ),
            ),
            actual = mapped.quotes,
        )
    }

    @Test
    fun `GIVEN a quote that starts beyond the text WHEN mapping THEN it is dropped`() {
        // Given
        val quotes = listOf(
            quote(
                start = 60,
                end = 70,
            ),
        )

        // When
        val mapped = mapUnreported(listOf(answer(quotes))).single()

        // Then
        assertEquals(
            expected = emptyList(),
            actual = mapped.quotes,
        )
    }

    @Test
    fun `GIVEN an empty quote among others WHEN mapping THEN only that one is dropped`() {
        // Given
        val quotes = listOf(
            quote(
                start = 5,
                end = 5,
            ),
            quote(
                start = 19,
                end = 39,
            ),
        )

        // When
        val mapped = mapUnreported(listOf(answer(quotes))).single()

        // Then
        assertEquals(
            expected = listOf(
                ChatQuoteUiModel(
                    start = 19,
                    end = 39,
                ),
            ),
            actual = mapped.quotes,
        )
    }

    @Test
    fun `GIVEN a backwards quote among others WHEN mapping THEN only that one is dropped`() {
        // Given
        val quotes = listOf(
            quote(
                start = 39,
                end = 19,
            ),
            quote(
                start = 41,
                end = 52,
            ),
        )

        // When
        val mapped = mapUnreported(listOf(answer(quotes))).single()

        // Then
        assertEquals(
            expected = listOf(
                ChatQuoteUiModel(
                    start = 41,
                    end = 52,
                ),
            ),
            actual = mapped.quotes,
        )
    }

    @Test
    fun `GIVEN a quote that starts inside the previous one WHEN mapping THEN only the first is kept`() {
        // Given
        val quotes = listOf(
            quote(
                start = 19,
                end = 39,
            ),
            quote(
                start = 30,
                end = 45,
            ),
        )

        // When
        val mapped = mapUnreported(listOf(answer(quotes))).single()

        // Then
        assertEquals(
            expected = listOf(
                ChatQuoteUiModel(
                    start = 19,
                    end = 39,
                ),
            ),
            actual = mapped.quotes,
        )
    }

    @Test
    fun `GIVEN a quote after one dropped for overlapping WHEN mapping THEN it is kept past the last kept one`() {
        // Given
        val quotes = listOf(
            quote(
                start = 19,
                end = 39,
            ),
            quote(
                start = 30,
                end = 50,
            ),
            quote(
                start = 41,
                end = 52,
            ),
        )

        // When
        val mapped = mapUnreported(listOf(answer(quotes))).single()

        // Then
        assertEquals(
            expected = listOf(
                ChatQuoteUiModel(
                    start = 19,
                    end = 39,
                ),
                ChatQuoteUiModel(
                    start = 41,
                    end = 52,
                ),
            ),
            actual = mapped.quotes,
        )
    }

    @Test
    fun `GIVEN two quotes with the same range WHEN mapping THEN a single range is left`() {
        // Given
        val quotes = listOf(
            quote(
                start = 19,
                end = 39,
            ),
            quote(
                start = 19,
                end = 39,
            ),
        )

        // When
        val mapped = mapUnreported(listOf(answer(quotes))).single()

        // Then
        assertEquals(
            expected = listOf(
                ChatQuoteUiModel(
                    start = 19,
                    end = 39,
                ),
            ),
            actual = mapped.quotes,
        )
    }

    @Test
    fun `GIVEN a refreshed text shorter than its quotes WHEN mapping THEN the ones that no longer fit are dropped`() {
        // Given
        val messages = listOf(
            message(
                id = "answer",
                role = ChatRoleModel.ASSISTANT,
                content = "Deus avisou Caim.",
                quotes = listOf(
                    quote(
                        start = 0,
                        end = 4,
                    ),
                    quote(
                        start = 19,
                        end = 39,
                    ),
                ),
            ),
        )

        // When
        val mapped = mapUnreported(messages).single()

        // Then
        assertEquals(
            expected = listOf(
                ChatQuoteUiModel(
                    start = 0,
                    end = 4,
                ),
            ),
            actual = mapped.quotes,
        )
    }

    @Test
    fun `GIVEN a question and an answer with quotes WHEN mapping THEN only the answer has ranges`() {
        // Given
        val messages = listOf(
            message(
                id = "question",
                role = ChatRoleModel.USER,
                content = "O que Deus disse a Caim?",
            ),
            answer(
                listOf(
                    quote(
                        start = 19,
                        end = 39,
                    ),
                ),
            ),
        )

        // When
        val mapped = mapUnreported(messages)

        // Then
        assertEquals(
            expected = listOf(0, 1),
            actual = mapped.map { message -> message.quotes.size },
        )
    }

    @Test
    fun `GIVEN an answer whose text was reported WHEN mapping THEN only it is reported`() {
        // Given
        val messages = listOf(
            message(
                id = "reported",
                role = ChatRoleModel.ASSISTANT,
                content = "Caim matou Abel por inveja.",
            ),
            message(
                id = "other",
                role = ChatRoleModel.ASSISTANT,
                content = "Sete era filho de Adão.",
            ),
        )

        // When
        val mapped = mapper.map(
            messages = messages,
            reportedContents = setOf("Caim matou Abel por inveja."),
        )

        // Then
        assertEquals(
            expected = listOf("reported" to true, "other" to false),
            actual = mapped.map { it.id to it.isReported },
        )
    }

    @Test
    fun `GIVEN a message of the person with a reported text WHEN mapping THEN it is not reported`() {
        // Given
        val messages = listOf(
            message(
                id = "question",
                role = ChatRoleModel.USER,
                content = "Caim matou Abel por inveja.",
            ),
        )

        // When
        val mapped = mapper.map(
            messages = messages,
            reportedContents = setOf("Caim matou Abel por inveja."),
        )

        // Then
        assertFalse(mapped.single().isReported)
    }

    private fun mapUnreported(messages: List<ChatMessageModel>): List<ChatMessageUiModel> = mapper.map(
        messages = messages,
        reportedContents = emptySet(),
    )

    private fun answer(quotes: List<ChatQuoteModel>): ChatMessageModel = message(
        id = "answer",
        role = ChatRoleModel.ASSISTANT,
        content = answerText,
        quotes = quotes,
    )

    private fun quote(
        start: Int,
        end: Int,
    ): ChatQuoteModel = ChatQuoteModel(
        start = start,
        end = end,
        reference = "Gênesis 4:7",
    )

    @Test
    fun `GIVEN quotes that cut a character of two units WHEN mapping THEN they are dropped and the whole one stays`() {
        // Given
        val content = "Ore \uD83D\uDE4F sempre"
        val messages = listOf(
            message(
                id = "answer",
                role = ChatRoleModel.ASSISTANT,
                content = content,
                quotes = listOf(
                    ChatQuoteModel(
                        start = 0,
                        end = 5,
                        reference = null,
                    ),
                    ChatQuoteModel(
                        start = 5,
                        end = 9,
                        reference = null,
                    ),
                    ChatQuoteModel(
                        start = 7,
                        end = content.length,
                        reference = null,
                    ),
                ),
            ),
        )

        // When
        val quotes = mapUnreported(messages).single().quotes

        // Then
        assertEquals(
            expected = listOf(
                ChatQuoteUiModel(
                    start = 7,
                    end = content.length,
                ),
            ),
            actual = quotes,
        )
    }

    private fun message(
        id: String,
        role: ChatRoleModel,
        content: String,
        quotes: List<ChatQuoteModel> = emptyList(),
        isStreaming: Boolean = false,
        isFailed: Boolean = false,
    ): ChatMessageModel = ChatMessageModel(
        id = id,
        role = role,
        content = content,
        quotes = quotes,
        isStreaming = isStreaming,
        isFailed = isFailed,
        createdAt = createdAt,
    )
}
