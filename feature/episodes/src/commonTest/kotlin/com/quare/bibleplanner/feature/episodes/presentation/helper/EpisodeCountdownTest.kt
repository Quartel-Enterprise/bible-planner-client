package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.core.chapterlistening.domain.episode.EpisodeCountdown
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class EpisodeCountdownTest {
    private val testScope = TestScope(StandardTestDispatcher())
    private lateinit var secondsLeft: MutableList<Int?>
    private lateinit var countdown: EpisodeCountdown
    private var endCount = 0

    @BeforeTest
    fun setUp() {
        secondsLeft = mutableListOf()
        endCount = 0
        countdown = EpisodeCountdown(testScope) { seconds -> secondsLeft += seconds }
    }

    @Test
    fun `GIVEN a countdown started WHEN its 5 seconds pass THEN counts down and ends once`() = testScope.runTest {
        // Given
        countdown.start { endCount++ }

        // When
        advanceTimeBy(5_001)

        // Then
        assertEquals(listOf<Int?>(5, 4, 3, 2, 1), secondsLeft)
        assertEquals(1, endCount)
    }

    @Test
    fun `GIVEN a countdown under way WHEN cancelling it THEN clears the seconds and never ends`() = testScope.runTest {
        // Given
        countdown.start { endCount++ }
        runCurrent()

        // When
        countdown.cancel()
        advanceTimeBy(10_000)

        // Then
        assertEquals(listOf(5, null), secondsLeft)
        assertEquals(0, endCount)
    }

    @Test
    fun `GIVEN a countdown under way WHEN starting another THEN only the new one ends`() = testScope.runTest {
        // Given
        var firstEnds = 0
        countdown.start { firstEnds++ }
        advanceTimeBy(2_001)

        // When
        countdown.start { endCount++ }
        advanceTimeBy(10_000)

        // Then
        assertEquals(0, firstEnds)
        assertEquals(1, endCount)
    }
}
