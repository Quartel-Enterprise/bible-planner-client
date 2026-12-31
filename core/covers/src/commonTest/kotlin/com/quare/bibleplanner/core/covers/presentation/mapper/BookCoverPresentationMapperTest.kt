package com.quare.bibleplanner.core.covers.presentation.mapper

import com.quare.bibleplanner.core.covers.domain.model.BookCoverState
import com.quare.bibleplanner.core.covers.domain.model.BookFinaleState
import com.quare.bibleplanner.core.covers.presentation.model.BookCoverPresentationModel
import com.quare.bibleplanner.core.model.book.BookId
import kotlin.test.Test
import kotlin.test.assertEquals

internal class BookCoverPresentationMapperTest {
    private lateinit var state: BookCoverState

    @Test
    fun `GIVEN a book with unread chapters WHEN mapping THEN keeps its share without the check or the finale`() {
        // Given
        prepareScenario(
            readShare = 0.25f,
            finale = BookFinaleState.NOT_FINISHED,
        )

        // When
        val model = state.toPresentationModel()

        // Then
        assertEquals(
            expected = BookCoverPresentationModel(
                readShare = 0.25f,
                isCheckVisible = false,
                isFinaleVisible = false,
            ),
            actual = model,
        )
    }

    @Test
    fun `GIVEN a finished book whose finale waits WHEN mapping THEN shows the check and hides the finale`() {
        // Given
        prepareScenario(
            readShare = 1f,
            finale = BookFinaleState.WAITING_TO_BE_SEEN,
        )

        // When
        val model = state.toPresentationModel()

        // Then
        assertEquals(
            expected = BookCoverPresentationModel(
                readShare = 1f,
                isCheckVisible = true,
                isFinaleVisible = false,
            ),
            actual = model,
        )
    }

    @Test
    fun `GIVEN a finished book whose finale was seen WHEN mapping THEN shows the check and the finale`() {
        // Given
        prepareScenario(
            readShare = 1f,
            finale = BookFinaleState.SEEN,
        )

        // When
        val model = state.toPresentationModel()

        // Then
        assertEquals(
            expected = BookCoverPresentationModel(
                readShare = 1f,
                isCheckVisible = true,
                isFinaleVisible = true,
            ),
            actual = model,
        )
    }

    private fun prepareScenario(
        readShare: Float,
        finale: BookFinaleState,
    ) {
        state = BookCoverState(
            bookId = BookId.RUT,
            readShare = readShare,
            finale = finale,
        )
    }
}
