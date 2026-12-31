package com.quare.bibleplanner.core.covers.domain.usecase.impl

import com.quare.bibleplanner.core.covers.domain.model.BookCoverState
import com.quare.bibleplanner.core.covers.domain.model.BookFinaleState
import com.quare.bibleplanner.core.covers.fixture.bookModel
import com.quare.bibleplanner.core.covers.fixture.readChapter
import com.quare.bibleplanner.core.covers.fixture.unreadChapter
import com.quare.bibleplanner.core.model.book.BookId
import kotlin.test.Test
import kotlin.test.assertEquals

internal class BookCoverStateMapperTest {
    private val mapper = BookCoverStateMapper()

    @Test
    fun `GIVEN a book with no chapters WHEN mapping THEN nothing is read and it is not finished`() {
        // Given
        val book = bookModel(
            id = BookId.RUT,
            chapters = emptyList(),
        )

        // When
        val state = mapper.map(
            book = book,
            seenCompletedAt = null,
        )

        // Then
        assertEquals(ruthState(0f, BookFinaleState.NOT_FINISHED), state)
    }

    @Test
    fun `GIVEN one of four chapters read WHEN mapping THEN gives the share and no finale`() {
        // Given
        val book = bookModel(
            id = BookId.RUT,
            chapters = listOf(readChapter(1, 10L), unreadChapter(2), unreadChapter(3), unreadChapter(4)),
        )

        // When
        val state = mapper.map(
            book = book,
            seenCompletedAt = null,
        )

        // Then
        assertEquals(ruthState(0.25f, BookFinaleState.NOT_FINISHED), state)
    }

    @Test
    fun `GIVEN a finished book never seen WHEN mapping THEN its finale waits`() {
        // Given
        val book = bookModel(
            id = BookId.RUT,
            chapters = listOf(readChapter(1, 10L), readChapter(2, 20L)),
        )

        // When
        val state = mapper.map(
            book = book,
            seenCompletedAt = null,
        )

        // Then
        assertEquals(ruthState(1f, BookFinaleState.WAITING_TO_BE_SEEN), state)
    }

    @Test
    fun `GIVEN chapters read before the times were kept WHEN the finale was seen THEN stays seen`() {
        // Given
        val book = bookModel(
            id = BookId.RUT,
            chapters = listOf(readChapter(1, null), readChapter(2, null)),
        )

        // When
        val state = mapper.map(
            book = book,
            seenCompletedAt = 0L,
        )

        // Then
        assertEquals(ruthState(1f, BookFinaleState.SEEN), state)
    }

    @Test
    fun `GIVEN a finale seen for an earlier completion WHEN mapping THEN the finale waits again`() {
        // Given
        val book = bookModel(
            id = BookId.RUT,
            chapters = listOf(readChapter(1, 30L), readChapter(2, 20L)),
        )

        // When
        val state = mapper.map(
            book = book,
            seenCompletedAt = 20L,
        )

        // Then
        assertEquals(ruthState(1f, BookFinaleState.WAITING_TO_BE_SEEN), state)
    }

    private fun ruthState(
        readShare: Float,
        finale: BookFinaleState,
    ): BookCoverState = BookCoverState(
        bookId = BookId.RUT,
        readShare = readShare,
        finale = finale,
    )
}
