package com.quare.bibleplanner.feature.books.presentation.viewmodel

import com.quare.bibleplanner.feature.books.presentation.model.BookLayoutFormat
import kotlin.test.Test
import kotlin.test.assertEquals

internal class BookLayoutSelectionTest {
    private val selection = BookLayoutSelection()

    @Test
    fun `GIVEN two picks in a row WHEN the first one is delivered late THEN the second one stays`() {
        // Given
        selection.select(BookLayoutFormat.GridMedium)
        selection.select(BookLayoutFormat.GridDense)

        // When
        selection.restore(BookLayoutFormat.GridMedium.name)

        // Then
        assertEquals(
            expected = BookLayoutFormat.GridDense,
            actual = selection.current,
        )
    }

    @Test
    fun `GIVEN a pick already saved WHEN the preference changes again THEN it follows the preference`() {
        // Given
        selection.select(BookLayoutFormat.GridDense)
        selection.restore(BookLayoutFormat.GridDense.name)

        // When
        selection.restore(BookLayoutFormat.Grid.name)

        // Then
        assertEquals(
            expected = BookLayoutFormat.Grid,
            actual = selection.current,
        )
    }

    @Test
    fun `GIVEN nothing picked WHEN restoring an unknown name THEN keeps the medium grid`() {
        // Given
        val unknownName = "Carousel"

        // When
        selection.restore(unknownName)

        // Then
        assertEquals(
            expected = BookLayoutFormat.GridMedium,
            actual = selection.current,
        )
    }
}
