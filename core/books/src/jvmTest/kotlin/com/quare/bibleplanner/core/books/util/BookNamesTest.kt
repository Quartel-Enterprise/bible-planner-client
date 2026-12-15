package com.quare.bibleplanner.core.books.util

import bibleplanner.core.books.generated.strings.BundledStrings
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.BundledString
import com.quare.bibleplanner.core.utils.locale.Language
import kotlinx.coroutines.test.runTest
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
    fun `GIVEN an English app WHEN getting the book names THEN names a few books with their own names`() = runTest {
        // Given
        Locale.setDefault(Locale.ENGLISH)
        val expectedNames = mapOf(
            BookId.GEN to "Genesis",
            BookId.FIRST_SA to "1 Samuel",
            BookId.SECOND_SA to "2 Samuel",
            BookId.REV to "Revelation",
        )

        // When
        val bookNames = getBookNames()

        // Then
        assertEquals(BookId.entries.toSet(), bookNames.keys)
        assertEquals(expectedNames, bookNames.filterKeys { it in expectedNames })
    }

    @Test
    fun `GIVEN every book WHEN getting its name in each language THEN reads the string named after its id`() {
        // Given
        val books = BookId.entries

        // When
        val mismatches = Language.entries.flatMap { language ->
            val names = getBookNames(language)
            books.filter { book -> names[book] != book.bundledName().get(language) }
        }

        // Then
        assertEquals(emptyList(), mismatches)
    }

    // Why: the generated strings are named after the book ids, so a swapped pair in the mapping shows up here.
    private fun BookId.bundledName(): BundledString = BundledStrings::class.java
        .getMethod("getBook_${name.lowercase()}")
        .invoke(BundledStrings) as BundledString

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
