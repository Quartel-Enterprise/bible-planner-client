package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.core.episodes.domain.model.isLocked
import com.quare.bibleplanner.core.episodes.testing.episode
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

internal class EpisodeLockTest {
    @Test
    fun `GIVEN the introduction episode and a free user WHEN checking the lock THEN it is unlocked`() {
        // Given
        val introduction = episode(0)

        // When
        val isLocked = introduction.isLocked(isPro = false)

        // Then
        assertFalse(isLocked)
    }

    @Test
    fun `GIVEN another episode and a free user WHEN checking the lock THEN it is locked`() {
        // Given
        val firstEpisode = episode(1)

        // When
        val isLocked = firstEpisode.isLocked(isPro = false)

        // Then
        assertTrue(isLocked)
    }

    @Test
    fun `GIVEN another episode and a Pro user WHEN checking the lock THEN it is unlocked`() {
        // Given
        val firstEpisode = episode(1)

        // When
        val isLocked = firstEpisode.isLocked(isPro = true)

        // Then
        assertFalse(isLocked)
    }
}
