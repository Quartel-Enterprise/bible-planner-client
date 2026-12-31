package com.quare.bibleplanner.android.designsystem.cover

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds

internal class CoverPlaybackTest {
    @Test
    fun `GIVEN a whole loop left WHEN running to its end THEN it goes four times faster`() {
        // Given
        val remainingTime = 8.seconds

        // When
        val speed = getSpeedToLoopEnd(remainingTime)

        // Then
        assertEquals(4f, speed)
    }

    @Test
    fun `GIVEN three seconds of loop left WHEN running to its end THEN it takes two seconds`() {
        // Given
        val remainingTime = 3.seconds

        // When
        val speed = getSpeedToLoopEnd(remainingTime)

        // Then
        assertEquals(1.5f, speed)
    }

    @Test
    fun `GIVEN a second of loop left WHEN running to its end THEN it keeps its own speed`() {
        // Given
        val remainingTime = 1.seconds

        // When
        val speed = getSpeedToLoopEnd(remainingTime)

        // Then
        assertEquals(1f, speed)
    }
}
