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

    @Test
    fun `GIVEN a phone with a large font WHEN counting columns THEN every grid has 2`() {
        // Given
        val fontScale = 1.5f

        // When
        val counts = columnCounts(
            isWide = false,
            foldHalfWidth = null,
            fontScale = fontScale,
        )

        // Then
        assertEquals(
            expected = listOf(1, 2, 2, 2),
            actual = counts,
        )
    }

    @Test
    fun `GIVEN a phone with a slightly larger font WHEN counting columns THEN the grids keep 2 3 and 4`() {
        // Given
        val fontScale = 1.3f

        // When
        val counts = columnCounts(
            isWide = false,
            foldHalfWidth = null,
            fontScale = fontScale,
        )

        // Then
        assertEquals(
            expected = listOf(1, 2, 3, 4),
            actual = counts,
        )
    }

    @Test
    fun `GIVEN a wide screen with a large font WHEN counting columns THEN the grids have at most the cards that fit`() {
        // Given
        val fontScale = 1.5f

        // When
        val counts = columnCounts(
            isWide = true,
            foldHalfWidth = null,
            fontScale = fontScale,
        )

        // Then
        assertEquals(
            expected = listOf(2, 3, 4, 4),
            actual = counts,
        )
    }

    @Test
    fun `GIVEN roomy halves across a hinge with a large font WHEN counting columns THEN each half has 2`() {
        // Given
        val fontScale = 1.5f

        // When
        val counts = columnCounts(
            isWide = true,
            foldHalfWidth = 400.dp,
            fontScale = fontScale,
        )

        // Then
        assertEquals(
            expected = listOf(2, 4, 4, 4),
            actual = counts,
        )
    }

    private fun columnCounts(
        isWide: Boolean,
        foldHalfWidth: Dp?,
        fontScale: Float = 1f,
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
            contentWidth = if (isWide) 768.dp else 328.dp,
            gridSpacing = 8.dp,
            fontScale = fontScale,
        )
    }
}
