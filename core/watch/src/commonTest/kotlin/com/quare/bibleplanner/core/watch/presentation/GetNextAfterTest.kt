package com.quare.bibleplanner.core.watch.presentation

import kotlin.test.Test
import kotlin.test.assertEquals

internal class GetNextAfterTest {
    private val options = listOf("slow", "normal", "fast")

    @Test
    fun `GIVEN an option in the middle WHEN getting the next THEN is the one after it`() {
        // Given
        val current = "normal"

        // When
        val next = options.getNextAfter(current)

        // Then
        assertEquals("fast", next)
    }

    @Test
    fun `GIVEN the last option WHEN getting the next THEN wraps to the first`() {
        // Given
        val current = "fast"

        // When
        val next = options.getNextAfter(current)

        // Then
        assertEquals("slow", next)
    }

    @Test
    fun `GIVEN a value that is not an option WHEN getting the next THEN is the first`() {
        // Given
        val current = "custom"

        // When
        val next = options.getNextAfter(current)

        // Then
        assertEquals("slow", next)
    }
}
