package com.quare.bibleplanner.core.books.util

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language
import kotlin.test.Test
import kotlin.test.assertEquals

internal class BookNameHelperTest {
    @Test
    fun `GIVEN every book WHEN reading its name THEN no two books share a name`() {
        // Given
        val books = BookId.entries

        // When
        val names = books.map(BookId::getBookName)

        // Then
        assertEquals(books.size, names.toSet().size)
    }

    // The app has one language while this runs, so at least two of the three aren't the app's.
    @Test
    fun `GIVEN every language WHEN getting the name of a book in each THEN names it in the language asked for`() {
        // Given
        val languages = Language.entries

        // When
        val names = languages.associateWith { language -> BookId.EXO.getBookName(language) }

        // Then
        assertEquals(
            mapOf(
                Language.ENGLISH to "Exodus",
                Language.PORTUGUESE_BRAZIL to "Êxodo",
                Language.SPANISH to "Éxodo",
            ),
            names,
        )
    }
}
