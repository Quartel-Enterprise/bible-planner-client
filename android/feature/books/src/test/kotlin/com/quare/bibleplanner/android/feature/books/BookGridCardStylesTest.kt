package com.quare.bibleplanner.android.feature.books

import com.quare.bibleplanner.feature.books.presentation.model.BookLayoutFormat
import kotlin.test.Test
import kotlin.test.assertEquals

internal class BookGridCardStylesTest {
    @Test
    fun `GIVEN the dense grid WHEN the font gets large THEN its cards show the chapter count`() {
        // Given
        val layoutFormat = BookLayoutFormat.GridDense

        // When
        val compactByLargeFont = listOf(false, true).associateWith { hasLargeFont ->
            getBookGridCardStyle(
                layoutFormat = layoutFormat,
                hasLargeFont = hasLargeFont,
            ).isCompact
        }

        // Then
        assertEquals(
            expected = mapOf(
                false to true,
                true to false,
            ),
            actual = compactByLargeFont,
        )
    }
}
