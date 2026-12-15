package com.quare.bibleplanner.feature.bookdetails.presentation.utils

import bibleplanner.feature.book_details.generated.strings.BundledStrings
import com.quare.bibleplanner.core.books.util.getBookNames
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.BundledString
import com.quare.bibleplanner.core.utils.locale.Language
import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

internal class BookSynopsisReadTest {
    private val originalLocale: Locale = Locale.getDefault()

    @AfterTest
    fun tearDown() {
        Locale.setDefault(originalLocale)
    }

    @Test
    fun `GIVEN each supported language WHEN reading every synopsis THEN no two books share one`() {
        // Given
        val languages = Language.entries

        // When
        val distinctCounts = languages.map { language ->
            BookId.entries
                .map { book -> book.readSynopsis(language) }
                .toSet()
                .size
        }

        // Then
        assertEquals(languages.map { BookId.entries.size }, distinctCounts)
    }

    @Test
    fun `GIVEN every book WHEN reading its synopsis in each language THEN each language has its own text`() {
        // Given
        val books = BookId.entries

        // When
        val untranslated = books.filter { book ->
            Language.entries
                .map(book::readSynopsis)
                .toSet()
                .size <
                Language.entries.size
        }

        // Then
        assertEquals(emptyList(), untranslated)
    }

    @Test
    fun `GIVEN Genesis WHEN reading its synopsis in English THEN reads the Genesis text`() {
        // Given
        val book = BookId.GEN

        // When
        val synopsis = book.readSynopsis(Language.ENGLISH)

        // Then
        assertTrue(synopsis.startsWith("Genesis narrates the beginning of everything"))
    }

    @Test
    fun `GIVEN an English app WHEN reading a synopsis in Spanish THEN reads the Spanish text`() {
        // Given
        Locale.setDefault(Locale.ENGLISH)

        // When
        val spanish = BookId.GEN.readSynopsis(Language.SPANISH)

        // Then
        assertNotEquals(BookId.GEN.readSynopsis(), spanish)
        Locale.setDefault(Locale.forLanguageTag("es"))
        assertEquals(BookId.GEN.readSynopsis(), spanish)
    }

    @Test
    fun `GIVEN the app language changes WHEN reading a synopsis again THEN follows the new language`() {
        // Given
        Locale.setDefault(Locale.forLanguageTag("pt-BR"))
        val portuguese = BookId.GEN.readSynopsis()

        // When
        Locale.setDefault(Locale.forLanguageTag("es"))
        val spanish = BookId.GEN.readSynopsis()

        // Then
        assertNotEquals(portuguese, spanish)
    }

    @Test
    fun `GIVEN a language the app does not translate WHEN reading a synopsis THEN falls back to English`() {
        // Given
        Locale.setDefault(Locale.ENGLISH)
        val english = BookId.GEN.readSynopsis()

        // When
        Locale.setDefault(Locale.FRANCE)
        val french = BookId.GEN.readSynopsis()

        // Then
        assertEquals(english, french)
    }

    @Test
    fun `GIVEN every book WHEN reading its synopsis in each language THEN reads the synopsis named after the book`() {
        // Given
        Locale.setDefault(Locale.ENGLISH)
        val englishNames = getBookNames(Language.ENGLISH)

        // When
        val mismatches = BookId.entries.filter { book ->
            val bundled = englishNames.getValue(book).bundledSynopsis()
            Language.entries.any { language -> book.readSynopsis(language) != bundled.get(language) }
        }

        // Then
        assertEquals(emptyList(), mismatches)
    }

    // Why: the generated synopses are named after the English book names, so a swapped pair shows up here.
    private fun String.bundledSynopsis(): BundledString = BundledStrings::class.java
        .getMethod("getBible_book_${lowercase().replace(' ', '_')}_synopsis")
        .invoke(BundledStrings) as BundledString
}
