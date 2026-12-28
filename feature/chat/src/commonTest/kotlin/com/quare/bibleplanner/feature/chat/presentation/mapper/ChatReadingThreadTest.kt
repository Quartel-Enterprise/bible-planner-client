package com.quare.bibleplanner.feature.chat.presentation.mapper

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.ChapterLocationModel
import com.quare.bibleplanner.feature.chat.domain.model.ChatContextModel
import com.quare.bibleplanner.feature.chat.domain.model.ChatConversationModel
import com.quare.bibleplanner.feature.chat.domain.model.ChatPlanDayModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

internal class ChatReadingThreadTest {
    private val planDay = ChatPlanDayModel(
        dayNumber = 4,
        weekNumber = 1,
        readingPlanType = "CHRONOLOGICAL",
    )
    private val firstSamuel3 = ChapterLocationModel(
        bookId = BookId.FIRST_SA,
        chapterNumber = 3,
    )

    @Test
    fun `GIVEN a day and a chapter WHEN getting their thread keys THEN each has its own slot`() {
        // Given
        val readings = listOf(
            reading(
                planDay = planDay,
                chapter = null,
            ),
            reading(
                planDay = null,
                chapter = firstSamuel3,
            ),
        )

        // When
        val keys = readings.map(ChatContextModel::getThreadKeyOrNull)

        // Then
        assertEquals(
            expected = listOf<String?>("day:CHRONOLOGICAL:1:4", "chapter:FIRST_SA:3"),
            actual = keys,
        )
    }

    @Test
    fun `GIVEN a reading that is neither a day nor a chapter WHEN getting its thread key THEN there is none`() {
        // Given
        val reading = reading(
            planDay = null,
            chapter = null,
        )

        // When
        val key = reading.getThreadKeyOrNull()

        // Then
        assertNull(key)
    }

    @Test
    fun `GIVEN a reading that is neither a day nor a chapter WHEN finding its conversation THEN there is none`() {
        // Given
        val reading = reading(
            planDay = null,
            chapter = null,
        )
        val conversations = listOf(
            conversation(
                planDay = null,
                chapter = null,
            ),
        )

        // When
        val latest = conversations.findLatestOf(reading)

        // Then
        assertNull(latest)
    }

    @Test
    fun `GIVEN the conversation of a day WHEN matching it with that day THEN it is of the reading`() {
        // Given
        val reading = reading(
            planDay = planDay,
            chapter = null,
        )
        val conversation = conversation(
            planDay = planDay,
            chapter = null,
        )

        // When
        val isOfReading = reading.isReadingOf(conversation)

        // Then
        assertTrue(isOfReading)
    }

    private fun reading(
        planDay: ChatPlanDayModel?,
        chapter: ChapterLocationModel?,
    ): ChatContextModel = ChatContextModel(
        label = "Leitura",
        passages = emptyList(),
        planDay = planDay,
        chapter = chapter,
    )

    private fun conversation(
        planDay: ChatPlanDayModel?,
        chapter: ChapterLocationModel?,
    ): ChatConversationModel = ChatConversationModel(
        id = "conversation-1",
        title = "Leitura",
        preview = null,
        contextLabel = null,
        planDay = planDay,
        chapter = chapter,
        updatedAt = Instant.parse("2026-08-11T10:00:00Z"),
    )
}
