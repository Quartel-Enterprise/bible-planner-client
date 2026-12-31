package com.quare.bibleplanner.android.designsystem.cover

import kotlin.test.Test
import kotlin.test.assertEquals

internal class CoverPlaybackTest {
    @Test
    fun `GIVEN a whole loop left WHEN running to its end THEN it goes four times faster`() {
        // Given
        val remainingSeconds = 8f

        // When
        val speed = getSpeedToLoopEnd(remainingSeconds)

        // Then
        assertEquals(4f, speed)
    }

    @Test
    fun `GIVEN three seconds of loop left WHEN running to its end THEN it takes two seconds`() {
        // Given
        val remainingSeconds = 3f

        // When
        val speed = getSpeedToLoopEnd(remainingSeconds)

        // Then
        assertEquals(1.5f, speed)
    }

    @Test
    fun `GIVEN a second of loop left WHEN running to its end THEN it keeps its own speed`() {
        // Given
        val remainingSeconds = 1f

        // When
        val speed = getSpeedToLoopEnd(remainingSeconds)

        // Then
        assertEquals(1f, speed)
    }
}
