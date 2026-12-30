package com.quare.bibleplanner.core.episodes.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

internal class EpisodeAccessTest {
    @Test
    fun `GIVEN the introduction episode 0 WHEN checking access THEN it is free`() {
        // Given
        val episode = episode(number = 0)

        // When
        val isFree = episode.isFree

        // Then
        assertTrue(isFree)
    }

    @Test
    fun `GIVEN episode 1 WHEN checking access THEN it needs Pro`() {
        // Given
        val episode = episode(number = 1)

        // When
        val isFree = episode.isFree

        // Then
        assertFalse(isFree)
    }

    @Test
    fun `GIVEN a short book series without an episode 0 WHEN checking access THEN nothing is free`() {
        // Given
        val episodes = listOf(
            episode(number = 1),
            episode(number = 2),
        )

        // When
        val freeEpisodes = episodes.filter(EpisodeModel::isFree)

        // Then
        assertEquals(emptyList(), freeEpisodes)
    }

    private fun episode(number: Int): EpisodeModel = EpisodeModel(
        number = number,
        chapters = null,
        version = 1,
        drawingUrl = null,
        languages = emptyMap(),
    )
}
