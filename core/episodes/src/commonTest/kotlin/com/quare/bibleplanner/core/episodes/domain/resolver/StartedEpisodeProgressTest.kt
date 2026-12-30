package com.quare.bibleplanner.core.episodes.domain.resolver

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeProgressModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSeriesProgressModel
import com.quare.bibleplanner.core.episodes.testing.ENGLISH_DURATION_SECONDS
import com.quare.bibleplanner.core.episodes.testing.episode
import com.quare.bibleplanner.core.episodes.testing.progress
import com.quare.bibleplanner.core.episodes.testing.seriesProgress
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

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

    @Test
    fun `GIVEN an episode heard partway in two languages WHEN finding its language THEN it is the latest one`() {
        // Given
        val progress = listOf(
            heardUntil(60.0).copy(updatedAtEpochMillis = 90),
            heardUntil(
                positionSeconds = 300.0,
                language = Language.PORTUGUESE_BRAZIL,
            ).copy(updatedAtEpochMillis = 10),
        )

        // When
        val language = genesis(progress).findHeardLanguageOrNull(1)

        // Then
        assertEquals(Language.ENGLISH, language)
    }

    @Test
    fun `GIVEN the latest language is no longer recorded WHEN finding the language heard THEN it is the one before`() {
        // Given
        val progress = listOf(
            heardUntil(60.0).copy(updatedAtEpochMillis = 10),
            heardUntil(
                positionSeconds = 300.0,
                language = Language.SPANISH,
            ).copy(updatedAtEpochMillis = 90),
        )

        // When
        val language = genesis(progress).findHeardLanguageOrNull(1)

        // Then
        assertEquals(Language.ENGLISH, language)
    }

    @Test
    fun `GIVEN an episode completed in one language WHEN finding the language heard partway THEN there is none`() {
        // Given
        val progress = listOf(
            heardUntil(60.0),
            progress(
                episode = 1,
                language = Language.PORTUGUESE_BRAZIL,
                isFinished = true,
            ),
        )

        // When
        val language = genesis(progress).findHeardLanguageOrNull(1)

        // Then
        assertNull(language)
    }

    @Test
    fun `GIVEN an episode finished WHEN checking if the series was heard THEN it was`() {
        // Given
        val progress = listOf(
            progress(
                episode = 1,
                isFinished = true,
            ),
        )

        // When
        val isHeard = genesis(progress).isHeard()

        // Then
        assertTrue(isHeard)
    }

    @Test
    fun `GIVEN an episode heard partway WHEN checking if the series was heard THEN it was`() {
        // Given
        val progress = listOf(heardUntil(60.0))

        // When
        val isHeard = genesis(progress).isHeard()

        // Then
        assertTrue(isHeard)
    }

    @Test
    fun `GIVEN no progress WHEN checking if the series was heard THEN it was not`() {
        // Given
        val progress = emptyList<EpisodeProgressModel>()

        // When
        val isHeard = genesis(progress).isHeard()

        // Then
        assertFalse(isHeard)
    }

    @Test
    fun `GIVEN an episode opened but never played WHEN checking if the series was heard THEN it was not`() {
        // Given
        val progress = listOf(heardUntil(0.0))

        // When
        val isHeard = genesis(progress).isHeard()

        // Then
        assertFalse(isHeard)
    }

    @Test
    fun `GIVEN an episode heard to its end then marked as not listened WHEN checking the series THEN it was heard`() {
        // Given
        val progress = listOf(heardUntil(ENGLISH_DURATION_SECONDS.toDouble()))

        // When
        val isHeard = genesis(progress).isHeard()

        // Then
        assertTrue(isHeard)
    }

    @Test
    fun `GIVEN only an episode the series no longer publishes WHEN checking if the series was heard THEN it was not`() {
        // Given
        val progress = listOf(
            progress(
                episode = 9,
                isFinished = true,
            ),
        )

        // When
        val isHeard = genesis(progress).isHeard()

        // Then
        assertFalse(isHeard)
    }

    private fun getStarted(progress: List<EpisodeProgressModel>): List<EpisodeProgressModel> =
        genesis(progress).getStartedProgress()

    private fun genesis(progress: List<EpisodeProgressModel>): EpisodeSeriesProgressModel = seriesProgress(
        bookId = BookId.GEN,
        episodes = listOf(episode(1)),
        progress = progress,
    )

    private fun heardUntil(
        positionSeconds: Double,
        language: Language = Language.ENGLISH,
    ): EpisodeProgressModel = progress(
        episode = 1,
        language = language,
        positionSeconds = positionSeconds,
    )
}
