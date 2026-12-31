package com.quare.bibleplanner.core.covers.domain.usecase.impl

import com.quare.bibleplanner.core.covers.domain.model.BookCoverState
import com.quare.bibleplanner.core.covers.domain.model.BookFinaleState
import com.quare.bibleplanner.core.covers.fixture.bookModel
import com.quare.bibleplanner.core.covers.fixture.readChapter
import com.quare.bibleplanner.core.model.book.BookId
import kotlin.test.Test
import kotlin.test.assertEquals

internal class GetBookCoverStateUseCaseTest {
    private val getBookCoverState = GetBookCoverStateUseCase(BookCoverStateMapper())

    @Test
    fun `GIVEN a finished book WHEN its finale was and was not seen THEN tells the two apart`() {
        // Given
        val book = bookModel(
            id = BookId.RUT,
            chapters = listOf(
                readChapter(
                    number = 1,
                    readAt = COMPLETED_AT,
                ),
            ),
        )

        // When
        val states = listOf(null, COMPLETED_AT).map { seenCompletedAt ->
            getBookCoverState(
                book = book,
                seenCompletedAt = seenCompletedAt,
            )
        }

        // Then
        assertEquals(
            listOf(BookFinaleState.WAITING_TO_BE_SEEN, BookFinaleState.SEEN).map { finale ->
                BookCoverState(
                    bookId = BookId.RUT,
                    readShare = 1f,
                    finale = finale,
                )
            },
            states,
        )
    }

    private companion object {
        const val COMPLETED_AT = 20L
    }
}
