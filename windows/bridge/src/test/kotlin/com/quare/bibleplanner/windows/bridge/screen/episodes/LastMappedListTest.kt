package com.quare.bibleplanner.windows.bridge.screen.episodes

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

internal class LastMappedListTest {
    private var mappedCount = 0
    private val lastMapped = LastMappedList<Int, String> { number ->
        mappedCount++
        "$number"
    }

    @Test
    fun `GIVEN a list already mapped WHEN mapping it again THEN gives the same one`() {
        // Given
        val source = listOf(1, 2)
        val first = lastMapped.getMapped(source)

        // When
        val second = lastMapped.getMapped(source)

        // Then
        assertSame(first, second)
        assertEquals(2, mappedCount)
    }

    @Test
    fun `GIVEN a list already mapped WHEN mapping another THEN maps it`() {
        // Given
        lastMapped.getMapped(listOf(1, 2))

        // When
        val mapped = lastMapped.getMapped(listOf(3))

        // Then
        assertEquals(listOf("3"), mapped)
    }
}
