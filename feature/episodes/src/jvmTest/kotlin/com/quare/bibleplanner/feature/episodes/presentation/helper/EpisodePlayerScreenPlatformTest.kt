package com.quare.bibleplanner.feature.episodes.presentation.helper

import kotlin.test.Test
import kotlin.test.assertFalse

internal class EpisodePlayerScreenPlatformTest {
    @Test
    fun `GIVEN the JVM WHEN asking whether it draws the episode player THEN it does not`() {
        // Given
        val platformValue = isEpisodePlayerScreenDrawn

        // When
        val isDrawn = platformValue

        // Then
        assertFalse(isDrawn)
    }
}
