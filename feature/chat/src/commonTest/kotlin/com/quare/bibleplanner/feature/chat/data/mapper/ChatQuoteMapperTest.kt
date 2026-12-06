package com.quare.bibleplanner.feature.chat.data.mapper

import com.quare.bibleplanner.core.provider.room.entity.ChatMessageQuoteEntity
import com.quare.bibleplanner.feature.chat.data.dto.ChatQuoteDto
import com.quare.bibleplanner.feature.chat.domain.model.ChatQuoteModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

internal class ChatQuoteMapperTest {
    private val mapper = ChatQuoteMapper()

    @Test
    fun `GIVEN an answer from a server that sends no quotes WHEN mapping THEN there are no quotes`() {
        // Given
        val dtos: List<ChatQuoteDto>? = null

        // When
        val quotes = mapper.map(dtos)

        // Then
        assertTrue(quotes.isEmpty())
    }

    @Test
    fun `GIVEN an answer that quotes nothing WHEN mapping THEN there are no quotes`() {
        // Given
        val dtos = emptyList<ChatQuoteDto>()

        // When
        val quotes = mapper.map(dtos)

        // Then
        assertTrue(quotes.isEmpty())
    }

    @Test
    fun `GIVEN complete quotes WHEN mapping THEN they are kept in the order they came`() {
        // Given
        val dtos = listOf(
            ChatQuoteDto(
                start = 19,
                end = 39,
                reference = "Gênesis 4:7",
            ),
            ChatQuoteDto(
                start = 60,
                end = 72,
                reference = "Gênesis 4:9",
            ),
        )

        // When
        val quotes = mapper.map(dtos)

        // Then
        assertEquals(
            expected = listOf(
                ChatQuoteModel(
                    start = 19,
                    end = 39,
                    reference = "Gênesis 4:7",
                ),
                ChatQuoteModel(
                    start = 60,
                    end = 72,
                    reference = "Gênesis 4:9",
                ),
            ),
            actual = quotes,
        )
    }

    @Test
    fun `GIVEN a quote without a reference WHEN mapping THEN it is kept without one`() {
        // Given
        val dtos = listOf(
            ChatQuoteDto(
                start = 19,
                end = 39,
                reference = null,
            ),
        )

        // When
        val quotes = mapper.map(dtos)

        // Then
        assertEquals(
            expected = listOf(
                ChatQuoteModel(
                    start = 19,
                    end = 39,
                    reference = null,
                ),
            ),
            actual = quotes,
        )
    }

    @Test
    fun `GIVEN a quote without a start among others WHEN mapping THEN only that one is dropped`() {
        // Given
        val dtos = listOf(
            ChatQuoteDto(
                start = 1,
                end = 5,
                reference = "Gênesis 4:1",
            ),
            ChatQuoteDto(
                start = null,
                end = 39,
                reference = "Gênesis 4:7",
            ),
            ChatQuoteDto(
                start = 60,
                end = 72,
                reference = "Gênesis 4:9",
            ),
        )

        // When
        val quotes = mapper.map(dtos)

        // Then
        assertEquals(
            expected = listOf("Gênesis 4:1", "Gênesis 4:9"),
            actual = quotes.map(ChatQuoteModel::reference),
        )
    }

    @Test
    fun `GIVEN a quote without an end among others WHEN mapping THEN only that one is dropped`() {
        // Given
        val dtos = listOf(
            ChatQuoteDto(
                start = 1,
                end = 5,
                reference = "Gênesis 4:1",
            ),
            ChatQuoteDto(
                start = 19,
                end = null,
                reference = "Gênesis 4:7",
            ),
            ChatQuoteDto(
                start = 60,
                end = 72,
                reference = "Gênesis 4:9",
            ),
        )

        // When
        val quotes = mapper.map(dtos)

        // Then
        assertEquals(
            expected = listOf("Gênesis 4:1", "Gênesis 4:9"),
            actual = quotes.map(ChatQuoteModel::reference),
        )
    }

    @Test
    fun `GIVEN the quotes of an answer WHEN mapping them to rows THEN each row keeps its message and its place`() {
        // Given
        val quotes = listOf(
            ChatQuoteModel(
                start = 19,
                end = 39,
                reference = "Gênesis 4:7",
            ),
            ChatQuoteModel(
                start = 60,
                end = 72,
                reference = null,
            ),
        )

        // When
        val entities = mapper.mapModels(
            messageId = "answer-1",
            quotes = quotes,
        )

        // Then
        assertEquals(
            expected = listOf("answer-1", "answer-1"),
            actual = entities.map(ChatMessageQuoteEntity::messageId),
        )
        assertEquals(
            expected = listOf(0, 1),
            actual = entities.map(ChatMessageQuoteEntity::position),
        )
        assertEquals(
            expected = listOf(19 to 39, 60 to 72),
            actual = entities.map { entity -> entity.startIndex to entity.endIndex },
        )
        assertEquals(
            expected = listOf("Gênesis 4:7", null),
            actual = entities.map(ChatMessageQuoteEntity::reference),
        )
    }

    @Test
    fun `GIVEN an answer without quotes WHEN mapping them to rows THEN there are no rows`() {
        // Given
        val quotes = emptyList<ChatQuoteModel>()

        // When
        val entities = mapper.mapModels(
            messageId = "answer-1",
            quotes = quotes,
        )

        // Then
        assertTrue(entities.isEmpty())
    }

    @Test
    fun `GIVEN rows out of order WHEN mapping them back THEN the quotes come sorted by position`() {
        // Given
        val entities = listOf(
            entity(
                position = 2,
                startIndex = 80,
                endIndex = 90,
                reference = "Gênesis 4:10",
            ),
            entity(
                position = 0,
                startIndex = 19,
                endIndex = 39,
                reference = "Gênesis 4:7",
            ),
            entity(
                position = 1,
                startIndex = 60,
                endIndex = 72,
                reference = null,
            ),
        )

        // When
        val quotes = mapper.mapEntities(entities)

        // Then
        assertEquals(
            expected = listOf(
                ChatQuoteModel(
                    start = 19,
                    end = 39,
                    reference = "Gênesis 4:7",
                ),
                ChatQuoteModel(
                    start = 60,
                    end = 72,
                    reference = null,
                ),
                ChatQuoteModel(
                    start = 80,
                    end = 90,
                    reference = "Gênesis 4:10",
                ),
            ),
            actual = quotes,
        )
    }

    @Test
    fun `GIVEN quotes the server sent unsorted WHEN saving and reading them back THEN their order is the same`() {
        // Given
        val quotes = listOf(
            ChatQuoteModel(
                start = 60,
                end = 72,
                reference = "Gênesis 4:9",
            ),
            ChatQuoteModel(
                start = 19,
                end = 39,
                reference = "Gênesis 4:7",
            ),
        )

        // When
        val readBack = mapper.mapEntities(
            mapper.mapModels(
                messageId = "answer-1",
                quotes = quotes,
            ),
        )

        // Then
        assertEquals(
            expected = quotes,
            actual = readBack,
        )
    }

    private fun entity(
        position: Int,
        startIndex: Int,
        endIndex: Int,
        reference: String?,
    ): ChatMessageQuoteEntity = ChatMessageQuoteEntity(
        id = position.toLong() + 1,
        messageId = "answer-1",
        position = position,
        startIndex = startIndex,
        endIndex = endIndex,
        reference = reference,
    )
}
