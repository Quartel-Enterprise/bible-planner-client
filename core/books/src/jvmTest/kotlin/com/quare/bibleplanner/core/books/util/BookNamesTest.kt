package com.quare.bibleplanner.core.books.util

import bibleplanner.core.books.generated.resources.Res
import bibleplanner.core.books.generated.resources.book_first_sa
import bibleplanner.core.books.generated.resources.book_gen
import bibleplanner.core.books.generated.resources.book_rev
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language
import kotlinx.coroutines.test.runTest
import org.jetbrains.compose.resources.getString
import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

internal class BookNamesTest {
    private val originalLocale: Locale = Locale.getDefault()

    @AfterTest
    fun tearDown() {
        Locale.setDefault(originalLocale)
    }

    @Test
    fun `GIVEN the book resources WHEN getting the book names THEN names every book with its own resource`() = runTest {
        // Given
        val expectedNames = mapOf(
            BookId.GEN to getString(Res.string.book_gen),
            BookId.FIRST_SA to getString(Res.string.book_first_sa),
            BookId.REV to getString(Res.string.book_rev),
        )

        // When
        val bookNames = getBookNames()

        // Then
        assertEquals(BookId.entries.toSet(), bookNames.keys)
        assertEquals(expectedNames, bookNames.filterKeys { it in expectedNames })
    }

    @Test
    fun `GIVEN an English app locale WHEN getting the book names in Portuguese THEN names them in Portuguese`() =
        runTest {
            // Given
            Locale.setDefault(Locale.forLanguageTag("pt-BR"))
            val portugueseNames = getBookNames()
            Locale.setDefault(Locale.forLanguageTag("en-US"))

            // When
            val bookNames = getBookNames(Language.PORTUGUESE_BRAZIL)

            // Then
            assertEquals(portugueseNames, bookNames)
            assertNotEquals(getBookNames(), bookNames)
        }
}
