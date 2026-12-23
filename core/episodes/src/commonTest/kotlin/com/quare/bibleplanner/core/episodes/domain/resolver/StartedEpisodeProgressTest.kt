package com.quare.bibleplanner.core.episodes.domain.resolver

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeProgressModel
import com.quare.bibleplanner.core.episodes.testing.episode
import com.quare.bibleplanner.core.episodes.testing.progress
import com.quare.bibleplanner.core.episodes.testing.seriesProgress
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Genesis has only episode 1, of 600 seconds in English and 1200 in Portuguese.
 */
internal class StartedEpisodeProgressTest {
    @Test
    fun `GIVEN an episode heard partway in two languages WHEN getting what was started THEN gives both`() {
        // Given
        val progress = listOf(
            heardUntil(60.0),
            heardUntil(
                positionSeconds = 90.0,
                language = Language.PORTUGUESE_BRAZIL,
            ),
        )

        // When
        val started = getStarted(progress)

        // Then
        assertEquals(progress, started)
    }

    @Test
    fun `GIVEN an episode completed in another language WHEN getting what was started THEN it is not one`() {
        // Given
        val completed = progress(
            episode = 1,
            positionSeconds = 600.0,
            isFinished = true,
        )
        val partway = heardUntil(
            positionSeconds = 60.0,
            language = Language.PORTUGUESE_BRAZIL,
        )

        // When
        val started = getStarted(listOf(completed, partway))

        // Then
        assertEquals(emptyList(), started)
    }

    @Test
    fun `GIVEN an episode stopped at its very end WHEN getting what was started THEN it is not one`() {
        // Given
        val progress = listOf(heardUntil(600.0))

        // When
        val started = getStarted(progress)

        // Then
        assertEquals(emptyList(), started)
    }

    @Test
    fun `GIVEN an episode never played WHEN getting what was started THEN it is not one`() {
        // Given
        val progress = listOf(heardUntil(0.0))

        // When
        val started = getStarted(progress)

        // Then
        assertEquals(emptyList(), started)
    }

    @Test
    fun `GIVEN an episode the series no longer has WHEN getting what was started THEN it is not one`() {
        // Given
        val progress = listOf(
            progress(
                episode = 2,
                positionSeconds = 60.0,
            ),
        )

        // When
        val started = getStarted(progress)

        // Then
        assertEquals(emptyList(), started)
    }

    private fun getStarted(progress: List<EpisodeProgressModel>): List<EpisodeProgressModel> = seriesProgress(
        bookId = BookId.GEN,
        episodes = listOf(episode(1)),
        progress = progress,
    ).getStartedProgress()

    private fun heardUntil(
        positionSeconds: Double,
        language: Language = Language.ENGLISH,
    ): EpisodeProgressModel = progress(
        episode = 1,
        language = language,
        positionSeconds = positionSeconds,
    )
}
