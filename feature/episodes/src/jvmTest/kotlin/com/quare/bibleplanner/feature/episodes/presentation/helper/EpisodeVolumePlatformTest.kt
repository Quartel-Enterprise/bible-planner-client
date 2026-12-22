package com.quare.bibleplanner.feature.episodes.presentation.helper

import kotlin.test.Test
import kotlin.test.assertFalse

internal class EpisodeVolumePlatformTest {
    @Test
    fun `GIVEN the JVM WHEN reading whether the player has a volume of its own THEN it has none`() {
        // Given

        // When
        val isInPlayer = isEpisodeVolumeInPlayer

        // Then
        assertFalse(isInPlayer)
    }
}
