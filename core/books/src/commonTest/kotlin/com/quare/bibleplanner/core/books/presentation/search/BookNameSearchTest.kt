package com.quare.bibleplanner.core.books.presentation.search

import com.quare.bibleplanner.core.books.domain.model.BookSearchCorrection
import com.quare.bibleplanner.core.books.domain.usecase.SearchBooksUseCase
import com.quare.bibleplanner.core.books.domain.usecase.englishBookNames
import com.quare.bibleplanner.core.books.domain.usecase.portugueseBookNames
import com.quare.bibleplanner.core.model.book.BookId
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class BookNameSearchTest {
    private val portugueseJoBooks = setOf(
        BookId.JOS,
        BookId.JOB,
        BookId.JOL,
        BookId.JON,
        BookId.JHN,
        BookId.FIRST_JN,
        BookId.SECOND_JN,
        BookId.THIRD_JN,
    )
    private val portugueseJoaoBooks = setOf(
        BookId.JHN,
        BookId.FIRST_JN,
        BookId.SECOND_JN,
        BookId.THIRD_JN,
    )
    private lateinit var bookNameSearch: BookNameSearch

    @BeforeTest
    fun setUp() {
        bookNameSearch = BookNameSearch(searchBooks = SearchBooksUseCase())
    }

    @Test
    fun `GIVEN a name typed without its accent WHEN searching THEN finds the book without a correction`() {
        // Given
        val query = "genesis"

        // When
        val result = bookNameSearch.search(
            query = query,
            bookNames = portugueseBookNames,
        )

        // Then
        assertEquals(
            BookNameSearchResult(
                bookIds = setOf(BookId.GEN),
                correction = null,
                pinnedName = null,
                searchedText = "genesis",
            ),
            result,
        )
    }

    @Test
    fun `GIVEN a misspelled name WHEN searching THEN finds the closest book with a correction`() {
        // Given
        val query = "genezis"

        // When
        val result = bookNameSearch.search(
            query = query,
            bookNames = portugueseBookNames,
        )

        // Then
        assertEquals(
            BookNameSearchResult(
                bookIds = setOf(BookId.GEN),
                correction = BookSearchCorrection(
                    bookId = BookId.GEN,
                    alternatives = emptyList(),
                ),
                pinnedName = null,
                searchedText = "genezis",
            ),
            result,
        )
    }

    @Test
    fun `GIVEN a short text WHEN searching without a pin THEN finds every name containing it`() {
        // Given
        val query = "Jó"

        // When
        val result = bookNameSearch.search(
            query = query,
            bookNames = portugueseBookNames,
        )

        // Then
        assertEquals(portugueseJoBooks, result.bookIds)
        assertNull(result.pinnedName)
    }

    @Test
    fun `GIVEN a pinned suggestion WHEN searching its exact name THEN shows only that book with the pinned name`() {
        // Given
        bookNameSearch.pin(BookId.JOB)
        val query = "Jó"

        // When
        val result = bookNameSearch.search(
            query = query,
            bookNames = portugueseBookNames,
        )

        // Then
        assertEquals(
            BookNameSearchResult(
                bookIds = setOf(BookId.JOB),
                correction = null,
                pinnedName = "Jó",
                searchedText = "jo",
            ),
            result,
        )
    }

    @Test
    fun `GIVEN a pinned name shared by numbered books WHEN searching it THEN shows the book and its numbered books`() {
        // Given
        bookNameSearch.pin(BookId.JHN)
        val query = "João"

        // When
        val result = bookNameSearch.search(
            query = query,
            bookNames = portugueseBookNames,
        )

        // Then
        assertEquals(portugueseJoaoBooks, result.bookIds)
        assertNull(result.correction)
        assertEquals("João", result.pinnedName)
    }

    @Test
    fun `GIVEN a pinned suggestion WHEN searching a different text THEN ignores the pin`() {
        // Given
        bookNameSearch.pin(BookId.JOB)
        val query = "Jo"

        // When
        val result = bookNameSearch.search(
            query = query,
            bookNames = portugueseBookNames,
        )

        // Then
        assertEquals(portugueseJoBooks, result.bookIds)
        assertNull(result.pinnedName)
    }

    @Test
    fun `GIVEN a pinned suggestion WHEN searching its name with a different case THEN ignores the pin`() {
        // Given
        bookNameSearch.pin(BookId.JOB)
        val query = "jó"

        // When
        val result = bookNameSearch.search(
            query = query,
            bookNames = portugueseBookNames,
        )

        // Then
        assertEquals(portugueseJoBooks, result.bookIds)
        assertNull(result.pinnedName)
    }

    @Test
    fun `GIVEN a suggestion pinned then unpinned WHEN searching its name THEN goes back to the plain search`() {
        // Given
        bookNameSearch.pin(BookId.JOB)
        bookNameSearch.unpin()
        val query = "Jó"

        // When
        val result = bookNameSearch.search(
            query = query,
            bookNames = portugueseBookNames,
        )

        // Then
        assertEquals(portugueseJoBooks, result.bookIds)
        assertNull(result.pinnedName)
    }

    @Test
    fun `GIVEN a pinned book missing from the names WHEN searching THEN ignores the pin`() {
        // Given
        bookNameSearch.pin(BookId.JOB)
        val namesWithoutJob = portugueseBookNames - BookId.JOB
        val query = "Jó"

        // When
        val result = bookNameSearch.search(
            query = query,
            bookNames = namesWithoutJob,
        )

        // Then
        assertEquals(portugueseJoBooks - BookId.JOB, result.bookIds)
        assertNull(result.pinnedName)
    }

    @Test
    fun `GIVEN a pinned English suggestion WHEN searching its name THEN leaves out names that only contain it`() {
        // Given
        bookNameSearch.pin(BookId.JHN)
        val query = "John"

        // When
        val result = bookNameSearch.search(
            query = query,
            bookNames = englishBookNames,
        )

        // Then
        assertEquals(
            setOf(BookId.JHN, BookId.FIRST_JN, BookId.SECOND_JN, BookId.THIRD_JN),
            result.bookIds,
        )
    }
}
