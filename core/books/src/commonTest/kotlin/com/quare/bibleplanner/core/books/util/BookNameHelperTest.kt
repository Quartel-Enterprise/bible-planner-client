package com.quare.bibleplanner.core.books.util

import com.quare.bibleplanner.core.model.book.BookId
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
}
