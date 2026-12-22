package com.quare.bibleplanner.feature.daystudy.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals

internal class DayStudyPanelRatioTest {
    @Test
    fun `GIVEN a wide window WHEN getting the range THEN the reader keeps from 30 to 80 percent`() {
        // Given
        val windowWidth = 2_000f

        // When
        val range = DayStudyPanelRatio.getRange(windowWidth)

        // Then
        assertRange(
            expectedMin = 0.3f,
            expectedMax = 0.8f,
            actual = range,
        )
    }

    @Test
    fun `GIVEN a window where 80 percent leaves a slit of a pane WHEN getting the range THEN the pane keeps 280`() {
        // Given
        val windowWidth = 700f

        // When
        val range = DayStudyPanelRatio.getRange(windowWidth)

        // Then
        assertRange(
            expectedMin = 0.3f,
            expectedMax = 0.6f,
            actual = range,
        )
    }

    @Test
    fun `GIVEN a window too narrow for both limits WHEN getting the range THEN only the 30 percent minimum is left`() {
        // Given
        val windowWidth = 320f

        // When
        val range = DayStudyPanelRatio.getRange(windowWidth)

        // Then
        assertRange(
            expectedMin = 0.3f,
            expectedMax = 0.3f,
            actual = range,
        )
    }

    @Test
    fun `GIVEN a window narrower than the smallest pane WHEN getting the range THEN it is still valid`() {
        // Given
        val windowWidth = 200f

        // When
        val range = DayStudyPanelRatio.getRange(windowWidth)

        // Then
        assertRange(
            expectedMin = 0.3f,
            expectedMax = 0.3f,
            actual = range,
        )
    }

    @Test
    fun `GIVEN a window not measured yet WHEN getting the range THEN it is still valid`() {
        // Given
        val windowWidth = 0f

        // When
        val range = DayStudyPanelRatio.getRange(windowWidth)

        // Then
        assertRange(
            expectedMin = 0.3f,
            expectedMax = 0.3f,
            actual = range,
        )
    }

    @Test
    fun `GIVEN no saved share WHEN getting the reading fraction THEN the pane opens at its default width`() {
        // Given
        val windowWidth = 1_000f

        // When
        val fraction = getReadingFraction(
            savedFraction = null,
            windowWidth = windowWidth,
        )

        // Then
        assertFraction(
            expected = 0.6f,
            actual = fraction,
        )
    }

    @Test
    fun `GIVEN no saved share on a bigger window WHEN getting the reading fraction THEN the rest goes to the text`() {
        // Given
        val windowWidth = 1_600f

        // When
        val fraction = getReadingFraction(
            savedFraction = null,
            windowWidth = windowWidth,
        )

        // Then
        assertFraction(
            expected = 0.75f,
            actual = fraction,
        )
    }

    @Test
    fun `GIVEN no saved share on a huge window WHEN getting the reading fraction THEN the reader gets 80 percent`() {
        // Given
        val windowWidth = 4_000f

        // When
        val fraction = getReadingFraction(
            savedFraction = null,
            windowWidth = windowWidth,
        )

        // Then
        assertFraction(
            expected = 0.8f,
            actual = fraction,
        )
    }

    @Test
    fun `GIVEN no saved share on a narrow window WHEN getting the reading fraction THEN the reader keeps 30 percent`() {
        // Given
        val windowWidth = 500f

        // When
        val fraction = getReadingFraction(
            savedFraction = null,
            windowWidth = windowWidth,
        )

        // Then
        assertFraction(
            expected = 0.3f,
            actual = fraction,
        )
    }

    @Test
    fun `GIVEN a default pane below 280 WHEN getting the reading fraction THEN the pane gets 280`() {
        // Given
        val defaultPaneWidth = 140f

        // When
        val fraction = DayStudyPanelRatio.getReadingFraction(
            savedFraction = null,
            windowWidth = 700f,
            defaultPaneWidth = defaultPaneWidth,
        )

        // Then
        assertFraction(
            expected = 0.6f,
            actual = fraction,
        )
    }

    @Test
    fun `GIVEN a saved share WHEN getting the reading fraction at several widths THEN it is the same at all of them`() {
        // Given
        val windowWidths = listOf(700f, 1_000f, 1_600f, 4_000f)

        // When
        val fractions = windowWidths.map { windowWidth ->
            getReadingFraction(
                savedFraction = 0.5f,
                windowWidth = windowWidth,
            )
        }

        // Then
        assertEquals(listOf(0.5f, 0.5f, 0.5f, 0.5f), fractions)
    }

    @Test
    fun `GIVEN a saved share too large for the window WHEN getting the reading fraction THEN the pane keeps 280`() {
        // Given
        val savedFraction = 0.75f

        // When
        val fraction = getReadingFraction(
            savedFraction = savedFraction,
            windowWidth = 700f,
        )

        // Then
        assertFraction(
            expected = 0.6f,
            actual = fraction,
        )
    }

    @Test
    fun `GIVEN a saved share above 80 percent WHEN getting the reading fraction THEN it is brought down to 80`() {
        // Given
        val savedFraction = 0.95f

        // When
        val fraction = getReadingFraction(
            savedFraction = savedFraction,
            windowWidth = 2_000f,
        )

        // Then
        assertFraction(
            expected = 0.8f,
            actual = fraction,
        )
    }

    @Test
    fun `GIVEN a saved share below 30 percent WHEN getting the reading fraction THEN it is brought up to 30`() {
        // Given
        val savedFraction = 0.1f

        // When
        val fraction = getReadingFraction(
            savedFraction = savedFraction,
            windowWidth = 2_000f,
        )

        // Then
        assertFraction(
            expected = 0.3f,
            actual = fraction,
        )
    }

    @Test
    fun `GIVEN a saved share on a window too narrow WHEN getting the reading fraction THEN the 30 percent wins`() {
        // Given
        val windowWidth = 320f

        // When
        val fraction = getReadingFraction(
            savedFraction = 0.5f,
            windowWidth = windowWidth,
        )

        // Then
        assertFraction(
            expected = 0.3f,
            actual = fraction,
        )
    }

    private fun getReadingFraction(
        savedFraction: Float?,
        windowWidth: Float,
    ): Float = DayStudyPanelRatio.getReadingFraction(
        savedFraction = savedFraction,
        windowWidth = windowWidth,
        defaultPaneWidth = DEFAULT_PANE_WIDTH,
    )

    private fun assertRange(
        expectedMin: Float,
        expectedMax: Float,
        actual: ClosedFloatingPointRange<Float>,
    ) {
        assertFraction(
            expected = expectedMin,
            actual = actual.start,
        )
        assertFraction(
            expected = expectedMax,
            actual = actual.endInclusive,
        )
    }

    private fun assertFraction(
        expected: Float,
        actual: Float,
    ) {
        assertEquals(
            expected = expected,
            actual = actual,
            absoluteTolerance = TOLERANCE,
        )
    }

    companion object {
        private const val DEFAULT_PANE_WIDTH = 400f
        private const val TOLERANCE = 0.0001f
    }
}
