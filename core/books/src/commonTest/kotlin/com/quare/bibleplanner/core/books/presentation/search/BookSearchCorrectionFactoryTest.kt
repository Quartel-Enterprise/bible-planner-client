package com.quare.bibleplanner.core.books.presentation.search

import com.quare.bibleplanner.core.books.domain.usecase.portugueseBookNames
import com.quare.bibleplanner.core.books.presentation.model.BookSearchCorrectionModel
import com.quare.bibleplanner.core.books.presentation.model.BookSearchSuggestionModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.search.domain.model.NameMatchCorrection
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class BookSearchCorrectionFactoryTest {
    private val joaoCorrection = NameMatchCorrection(
        id = BookId.JHN,
        alternatives = listOf(BookId.JOB, BookId.JOS, BookId.JOL, BookId.JON),
    )
    private val joaoBooks = listOf(BookId.JHN, BookId.FIRST_JN, BookId.SECOND_JN, BookId.THIRD_JN)

    @Test
    fun `GIVEN no correction WHEN creating the correction card THEN returns null`() {
        // Given
        val correction: NameMatchCorrection<BookId>? = null

        // When
        val model = createSearchCorrection(
            correction = correction,
            typedQuery = "genesis",
            bookNames = portugueseBookNames,
            shownBookIds = listOf(BookId.GEN),
            isAllowed = { true },
        )

        // Then
        assertNull(model)
    }

    @Test
    fun `GIVEN a correction but no book shown WHEN creating the correction card THEN returns null`() {
        // Given
        val shownBookIds = emptyList<BookId>()

        // When
        val model = createSearchCorrection(
            correction = joaoCorrection,
            typedQuery = "jao",
            bookNames = portugueseBookNames,
            shownBookIds = shownBookIds,
            isAllowed = { true },
        )

        // Then
        assertNull(model)
    }

    @Test
    fun `GIVEN the corrected book shown WHEN creating the card THEN names it with the trimmed query and suggestions`() {
        // Given
        val typedQuery = "  jao "

        // When
        val model = createSearchCorrection(
            correction = joaoCorrection,
            typedQuery = typedQuery,
            bookNames = portugueseBookNames,
            shownBookIds = joaoBooks,
            isAllowed = { true },
        )

        // Then
        assertEquals(
            BookSearchCorrectionModel(
                shownName = "João",
                typedQuery = "jao",
                suggestions = listOf(
                    BookSearchSuggestionModel(
                        id = BookId.JOB,
                        name = "Jó",
                    ),
                    BookSearchSuggestionModel(
                        id = BookId.JOS,
                        name = "Josué",
                    ),
                    BookSearchSuggestionModel(
                        id = BookId.JOL,
                        name = "Joel",
                    ),
                ),
            ),
            model,
        )
    }

    @Test
    fun `GIVEN the corrected book hidden WHEN creating the card THEN names the first book shown`() {
        // Given
        val shownBookIds = listOf(BookId.SECOND_JN, BookId.THIRD_JN)

        // When
        val model = createSearchCorrection(
            correction = joaoCorrection,
            typedQuery = "jao",
            bookNames = portugueseBookNames,
            shownBookIds = shownBookIds,
            isAllowed = { true },
        )

        // Then
        assertEquals("2 João", model?.shownName)
    }

    @Test
    fun `GIVEN the corrected book shown after another WHEN creating the card THEN names the corrected book`() {
        // Given
        val shownBookIds = listOf(BookId.FIRST_JN, BookId.JHN)

        // When
        val model = createSearchCorrection(
            correction = joaoCorrection,
            typedQuery = "jao",
            bookNames = portugueseBookNames,
            shownBookIds = shownBookIds,
            isAllowed = { true },
        )

        // Then
        assertEquals("João", model?.shownName)
    }

    @Test
    fun `GIVEN alternatives the filters reject WHEN creating the card THEN suggests only the allowed ones in order`() {
        // Given
        val allowed = setOf(BookId.JOS, BookId.JON)

        // When
        val model = createSearchCorrection(
            correction = joaoCorrection,
            typedQuery = "jao",
            bookNames = portugueseBookNames,
            shownBookIds = joaoBooks,
            isAllowed = { bookId -> bookId in allowed },
        )

        // Then
        assertEquals(listOf(BookId.JOS, BookId.JON), model?.suggestions?.map { it.id })
    }

    @Test
    fun `GIVEN alternatives without a name WHEN creating the card THEN leaves them out of the suggestions`() {
        // Given
        val bookNames = portugueseBookNames - BookId.JOB - BookId.JOL

        // When
        val model = createSearchCorrection(
            correction = joaoCorrection,
            typedQuery = "jao",
            bookNames = bookNames,
            shownBookIds = joaoBooks,
            isAllowed = { true },
        )

        // Then
        assertEquals(listOf(BookId.JOS, BookId.JON), model?.suggestions?.map { it.id })
    }

    @Test
    fun `GIVEN a shown book without a name WHEN creating the card THEN falls back to the book id`() {
        // Given
        val bookNames = portugueseBookNames - BookId.JHN

        // When
        val model = createSearchCorrection(
            correction = joaoCorrection,
            typedQuery = "jao",
            bookNames = bookNames,
            shownBookIds = joaoBooks,
            isAllowed = { true },
        )

        // Then
        assertEquals("JHN", model?.shownName)
    }
}
