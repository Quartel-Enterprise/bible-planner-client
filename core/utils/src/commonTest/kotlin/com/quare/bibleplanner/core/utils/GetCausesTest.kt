package com.quare.bibleplanner.core.utils

import kotlin.test.Test
import kotlin.test.assertEquals

internal class GetCausesTest {
    @Test
    fun `GIVEN a wrapped failure WHEN walking its causes THEN starts with it and goes inwards`() {
        // Given
        val origin = IllegalArgumentException("origin")
        val middle = IllegalStateException("middle", origin)
        val failure = RuntimeException("outer", middle)

        // When
        val causes = failure.getCauses().toList()

        // Then
        assertEquals(listOf(failure, middle, origin), causes)
    }

    @Test
    fun `GIVEN a chain with no end in sight WHEN walking its causes THEN stops`() {
        // Given
        val failure = (1..50).fold<Int, Throwable>(RuntimeException("origin")) { cause, number ->
            RuntimeException("wrapper $number", cause)
        }

        // When
        val causes = failure.getCauses().toList()

        // Then
        assertEquals(10, causes.size)
    }
}
