package com.quare.bibleplanner.android.designsystem.fold

import android.view.WindowManager.LayoutParams.MATCH_PARENT
import android.view.WindowManager.LayoutParams.WRAP_CONTENT
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals

internal class DialogWindowWidthTest {
    @Test
    fun `GIVEN a full width window over a book fold WHEN sizing it THEN it is as wide as the half`() {
        // Given
        val half = createHalf(width = 420.dp)

        // When
        val width = getWidthPx(
            half = half,
            defaultWindowWidthPx = MATCH_PARENT,
        )

        // Then
        assertEquals(840, width)
    }

    @Test
    fun `GIVEN a half narrower than a date picker WHEN sizing the window THEN the date picker still fits`() {
        // Given
        val half = createHalf(width = 300.dp)

        // When
        val width = getWidthPx(
            half = half,
            defaultWindowWidthPx = MATCH_PARENT,
        )

        // Then
        assertEquals(720, width)
    }

    @Test
    fun `GIVEN a window that wraps its content WHEN sizing it over a book fold THEN it keeps wrapping`() {
        // Given
        val half = createHalf(width = 420.dp)

        // When
        val width = getWidthPx(
            half = half,
            defaultWindowWidthPx = WRAP_CONTENT,
        )

        // Then
        assertEquals(WRAP_CONTENT, width)
    }

    @Test
    fun `GIVEN a half lying flat WHEN sizing the window THEN it keeps the full width`() {
        // Given
        val half = createHalf(
            width = 700.dp,
            isLyingFlat = true,
        )

        // When
        val width = getWidthPx(
            half = half,
            defaultWindowWidthPx = MATCH_PARENT,
        )

        // Then
        assertEquals(MATCH_PARENT, width)
    }

    @Test
    fun `GIVEN no fold WHEN sizing the window THEN it keeps the full width`() {
        // Given
        val half: WindowFoldHalf? = null

        // When
        val width = getWidthPx(
            half = half,
            defaultWindowWidthPx = MATCH_PARENT,
        )

        // Then
        assertEquals(MATCH_PARENT, width)
    }

    @Test
    fun `GIVEN a window already given the width of a half WHEN reading its default THEN it is the full width`() {
        // Given
        val windowWidthPx = 840

        // When
        val defaultWidth = toDefaultWindowWidth(windowWidthPx)

        // Then
        assertEquals(MATCH_PARENT, defaultWidth)
    }

    @Test
    fun `GIVEN a window that wraps its content WHEN reading its default THEN it keeps wrapping`() {
        // Given
        val windowWidthPx = WRAP_CONTENT

        // When
        val defaultWidth = toDefaultWindowWidth(windowWidthPx)

        // Then
        assertEquals(WRAP_CONTENT, defaultWidth)
    }

    private fun getWidthPx(
        half: WindowFoldHalf?,
        defaultWindowWidthPx: Int,
    ): Int = getDialogWindowWidthPx(
        half = half,
        defaultWindowWidthPx = defaultWindowWidthPx,
        density = Density(2f),
    )

    private fun createHalf(
        width: Dp,
        isLyingFlat: Boolean = false,
    ): WindowFoldHalf = WindowFoldHalf(
        startInset = 0.dp,
        topInset = 0.dp,
        width = width,
        centerOffset = IntOffset.Zero,
        isLyingFlat = isLyingFlat,
    )
}
