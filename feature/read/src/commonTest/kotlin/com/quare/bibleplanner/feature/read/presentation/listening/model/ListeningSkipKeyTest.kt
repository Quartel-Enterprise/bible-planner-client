package com.quare.bibleplanner.feature.read.presentation.listening.model

import kotlin.test.Test
import kotlin.test.assertEquals

internal class ListeningSkipKeyTest {
    @Test
    fun `GIVEN the keys of a video site WHEN reading what they skip THEN arrows move 5 seconds and J and L 10`() {
        // Given
        val skipKeys = ListeningSkipKey.entries

        // When
        val secondsByKey = skipKeys.associate { skipKey -> skipKey.key to skipKey.seconds }

        // Then
        assertEquals(
            expected = mapOf(
                "left" to -5,
                "right" to 5,
                "j" to -10,
                "l" to 10,
            ),
            actual = secondsByKey,
        )
    }
}
