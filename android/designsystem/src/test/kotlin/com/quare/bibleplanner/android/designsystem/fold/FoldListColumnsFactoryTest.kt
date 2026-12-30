package com.quare.bibleplanner.android.designsystem.fold

import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class FoldListColumnsFactoryTest {
    @Test
    fun `GIVEN a screen after the rail WHEN the hinge crosses it THEN two equal columns mirror around the hinge`() {
        // Given
        val screenWidth = 760

        // When
        val columns = createColumns(screenWidth = screenWidth)

        // Then
        assertEquals(
            FoldListColumns(
                startPadding = 16.dp,
                endPadding = 96.dp,
                columnWidth = 324.dp,
                gap = 0.dp,
            ),
            columns,
        )
    }

    @Test
    fun `GIVEN a hinge that takes room WHEN creating the columns THEN the gap covers it`() {
        // Given
        val hingeWidth = 20

        // When
        val columns = createColumns(
            screenWidth = 840,
            hingeWidth = hingeWidth,
        )

        // Then
        assertEquals(20.dp, columns?.gap)
    }

    @Test
    fun `GIVEN an item open beside the list WHEN the hinge is outside the list THEN there are no columns`() {
        // Given
        val screenWidth = 420

        // When
        val columns = createColumns(screenWidth = screenWidth)

        // Then
        assertNull(columns)
    }

    @Test
    fun `GIVEN a horizontal hinge WHEN creating the columns THEN there are none`() {
        // Given
        val orientation = WindowFoldOrientation.HORIZONTAL

        // When
        val columns = createColumns(
            screenWidth = 760,
            orientation = orientation,
        )

        // Then
        assertNull(columns)
    }

    private fun createColumns(
        screenWidth: Int,
        hingeWidth: Int = 0,
        orientation: WindowFoldOrientation = WindowFoldOrientation.VERTICAL,
    ): FoldListColumns? = createFoldListColumns(
        fold = WindowFold(
            bounds = IntRect(
                left = 420,
                top = 0,
                right = 420 + hingeWidth,
                bottom = 700,
            ),
            orientation = orientation,
            isHalfOpened = true,
        ),
        screenWidthPx = screenWidth,
        windowWidthPx = 840,
        density = Density(1f),
        layoutDirection = LayoutDirection.Ltr,
    )
}
