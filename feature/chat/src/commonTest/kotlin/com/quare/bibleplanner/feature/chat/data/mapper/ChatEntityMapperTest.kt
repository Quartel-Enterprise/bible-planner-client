package com.quare.bibleplanner.feature.chat.data.mapper

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.ChapterLocationModel
import com.quare.bibleplanner.core.provider.room.entity.ChatMessageEntity
import com.quare.bibleplanner.feature.chat.domain.model.ChatConversationModel
import com.quare.bibleplanner.feature.chat.domain.model.ChatMessageModel
import com.quare.bibleplanner.feature.chat.domain.model.ChatPlanDayModel
import com.quare.bibleplanner.feature.chat.domain.model.ChatRoleModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.time.Instant

internal class ChatEntityMapperTest {
    private val updatedAt = Instant.parse("2026-08-06T15:00:00Z")
    private val mapper = ChatEntityMapper()

    @Test
    fun `GIVEN a conversation WHEN caching and reading it back THEN nothing is lost`() {
        // Given
        val conversation = ChatConversationModel(
            id = "conversation-1",
            title = "Caim e Abel",
            preview = "Por que Caim matou Abel?",
            contextLabel = "Gênesis 4-7",
            planDay = ChatPlanDayModel(
                dayNumber = 4,
                weekNumber = 1,
                readingPlanType = "CHRONOLOGICAL",
            ),
            chapter = null,
            updatedAt = updatedAt,
        )

        // When
        val cached = mapper.mapConversation(conversation)

        // Then
        assertEquals(conversation, mapper.mapConversation(cached))
    }

    @Test
    fun `GIVEN a context-free conversation WHEN caching it THEN the empty fields survive`() {
        // Given
        val conversation = ChatConversationModel(
            id = "conversation-2",
            title = "Uma dúvida",
            preview = null,
            contextLabel = null,
            planDay = null,
            chapter = null,
            updatedAt = updatedAt,
        )

        // When
        val cached = mapper.mapConversation(conversation)

        // Then
        assertEquals(conversation, mapper.mapConversation(cached))
    }

    @Test
    fun `GIVEN a conversation about a chapter WHEN caching and reading it back THEN the chapter survives`() {
        // Given
        val conversation = chapterConversation()

        // When
        val restored = mapper.mapConversation(mapper.mapConversation(conversation))

        // Then
        assertEquals(
            expected = conversation,
            actual = restored,
        )
    }

    @Test
    fun `GIVEN a cached book id the app does not know WHEN reading it back THEN there is no chapter`() {
        // Given
        val cached = mapper.mapConversation(chapterConversation()).copy(chapterBookId = "ENOCH")

        // When
        val restored = mapper.mapConversation(cached)

        // Then
        assertEquals(
            expected = chapterConversation().copy(chapter = null),
            actual = restored,
        )
    }

    @Test
    fun `GIVEN a cached book without its chapter number WHEN reading it back THEN there is no chapter`() {
        // Given
        val cached = mapper.mapConversation(chapterConversation()).copy(chapterNumber = null)

        // When
        val restored = mapper.mapConversation(cached)

        // Then
        assertNull(restored.chapter)
    }

    @Test
    fun `GIVEN a streamed answer WHEN caching it THEN it comes back as a settled message`() {
        // Given
        val message = ChatMessageModel(
            id = "message-1",
            role = ChatRoleModel.ASSISTANT,
            content = "Caim matou Abel por inveja.",
            quotes = emptyList(),
            isStreaming = true,
            isFailed = false,
            createdAt = updatedAt,
        )

        // When
        val cached = mapper.mapMessage(
            conversationId = "conversation-1",
            model = message,
        )

        // Then
        assertEquals(message.copy(isStreaming = false), mapMessageWithoutQuotes(cached))
        assertFalse(mapMessageWithoutQuotes(cached).isStreaming)
    }

    @Test
    fun `GIVEN a question WHEN caching it THEN its author survives the round trip`() {
        // Given
        val message = ChatMessageModel(
            id = "message-2",
            role = ChatRoleModel.USER,
            content = "Por que Caim matou Abel?",
            quotes = emptyList(),
            isStreaming = false,
            isFailed = false,
            createdAt = updatedAt,
        )

        // When
        val cached = mapper.mapMessage(
            conversationId = "conversation-1",
            model = message,
        )

        // Then
        assertEquals("conversation-1", cached.conversationId)
        assertEquals(message, mapMessageWithoutQuotes(cached))
    }

    private fun chapterConversation(): ChatConversationModel = ChatConversationModel(
        id = "conversation-3",
        title = "O copeiro",
        preview = "Por que o copeiro esqueceu José?",
        contextLabel = "Gênesis 40",
        planDay = null,
        chapter = ChapterLocationModel(
            bookId = BookId.GEN,
            chapterNumber = 40,
        ),
        updatedAt = updatedAt,
    )

    private fun mapMessageWithoutQuotes(entity: ChatMessageEntity): ChatMessageModel = mapper.mapMessage(
        entity = entity,
        quotes = emptyList(),
    )
}
