package com.quare.bibleplanner.feature.read.presentation.screen.component

import kotlin.test.Test
import kotlin.test.assertEquals

internal class UntrimmedRangeTest {
    @Test
    fun `GIVEN a reader text with leading spaces WHEN mapping a trimmed range THEN shifts it past them`() {
        // Given
        val readerText = "  In the beginning"

        // When
        val range = (3..5).toUntrimmed(readerText)

        // Then
        assertEquals("the", readerText.substring(range))
    }
}
