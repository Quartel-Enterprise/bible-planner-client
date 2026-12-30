package com.quare.bibleplanner.android.feature.books

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.fold.FoldListColumns
import com.quare.bibleplanner.feature.books.presentation.model.BookLayoutFormat
import kotlin.test.Test
import kotlin.test.assertEquals

class BooksColumnCountTest {
    @Test
    fun `GIVEN a phone WHEN counting columns THEN the grids have 2 3 and 4`() {
        // Given
        val isWide = false

        // When
        val counts = columnCounts(
            isWide = isWide,
            foldHalfWidth = null,
        )

        // Then
        assertEquals(
            expected = listOf(1, 2, 3, 4),
            actual = counts,
        )
    }

    @Test
    fun `GIVEN a wide screen WHEN counting columns THEN the grids have 3 4 and 5`() {
        // Given
        val isWide = true

        // When
        val counts = columnCounts(
            isWide = isWide,
            foldHalfWidth = null,
        )

        // Then
        assertEquals(
            expected = listOf(2, 3, 4, 5),
            actual = counts,
        )
    }

    @Test
    fun `GIVEN roomy halves across a hinge WHEN counting columns THEN each half gets the phone columns`() {
        // Given
        val halfWidth = 400.dp

        // When
        val counts = columnCounts(
            isWide = true,
            foldHalfWidth = halfWidth,
        )

        // Then
        assertEquals(
            expected = listOf(2, 4, 6, 8),
            actual = counts,
        )
    }

    @Test
    fun `GIVEN narrow halves across a hinge WHEN counting columns THEN each half gets only the cards that fit`() {
        // Given
        val halfWidth = 244.dp

        // When
        val counts = columnCounts(
            isWide = true,
            foldHalfWidth = halfWidth,
        )

        // Then
        assertEquals(
            expected = listOf(2, 4, 6, 6),
            actual = counts,
        )
    }

    private fun columnCounts(
        isWide: Boolean,
        foldHalfWidth: Dp?,
    ): List<Int> = BookLayoutFormat.entries.map { layoutFormat ->
        getBooksColumnCount(
            layoutFormat = layoutFormat,
            isWide = isWide,
            foldColumns = foldHalfWidth?.let { halfWidth ->
                FoldListColumns(
                    startPadding = 16.dp,
                    endPadding = 16.dp,
                    columnWidth = halfWidth,
                    gap = 0.dp,
                )
            },
            gridSpacing = 8.dp,
        )
    }
}
