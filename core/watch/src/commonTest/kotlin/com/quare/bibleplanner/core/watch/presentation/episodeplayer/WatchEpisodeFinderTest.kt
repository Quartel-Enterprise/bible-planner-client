package com.quare.bibleplanner.core.watch.presentation.episodeplayer

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeFailureModel
import com.quare.bibleplanner.core.episodes.testing.episode
import com.quare.bibleplanner.core.episodes.testing.seriesProgress
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.watch.fake.failedWatchEpisodes
import com.quare.bibleplanner.core.watch.fake.watchEpisodes
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * Genesis has episodes 0, 1 and 4: 2 and 3 aren't published. The server lists them out of order.
 */
internal class WatchEpisodeFinderTest {
    private val genesis = seriesProgress(
        bookId = BookId.GEN,
        episodes = listOf(episode(4), episode(0), episode(1)),
    )
    private val exodus = seriesProgress(
        bookId = BookId.EXO,
        episodes = listOf(episode(0)),
    )

    @Test
    fun `GIVEN a loaded catalog WHEN finding the series of a book THEN gives it`() {
        // Given
        val episodes = watchEpisodes(series = listOf(genesis, exodus))

        // When
        val series = episodes.findSeriesOrNull(BookId.EXO)

        // Then
        assertEquals(exodus, series)
    }

    @Test
    fun `GIVEN a book with no series WHEN finding it THEN there is none`() {
        // Given
        val episodes = watchEpisodes(series = listOf(genesis))

        // When
        val series = episodes.findSeriesOrNull(BookId.EXO)

        // Then
        assertNull(series)
    }

    @Test
    fun `GIVEN a failed catalog WHEN finding the series of a book THEN there is none`() {
        // Given
        val episodes = failedWatchEpisodes(EpisodeFailureModel.NO_CONNECTION)

        // When
        val series = episodes.findSeriesOrNull(BookId.GEN)

        // Then
        assertNull(series)
    }

    @Test
    fun `GIVEN a published episode WHEN finding it THEN gives it`() {
        // Given
        val episodeNumber = 1

        // When
        val found = genesis.findEpisodeOrNull(episodeNumber)

        // Then
        assertEquals(episode(1), found)
    }

    @Test
    fun `GIVEN an episode not published WHEN finding it THEN there is none`() {
        // Given
        val episodeNumber = 2

        // When
        val found = genesis.findEpisodeOrNull(episodeNumber)

        // Then
        assertNull(found)
    }

    @Test
    fun `GIVEN episodes out of order WHEN finding the next THEN is the closest one after it`() {
        // Given
        val episodeNumber = 0

        // When
        val next = genesis.findNextEpisodeOrNull(episodeNumber)

        // Then
        assertEquals(1, next?.number)
    }

    @Test
    fun `GIVEN the next number not published WHEN finding the next THEN skips to the one that is`() {
        // Given
        val episodeNumber = 1

        // When
        val next = genesis.findNextEpisodeOrNull(episodeNumber)

        // Then
        assertEquals(4, next?.number)
    }

    @Test
    fun `GIVEN the last episode WHEN finding the next THEN there is none`() {
        // Given
        val episodeNumber = 4

        // When
        val next = genesis.findNextEpisodeOrNull(episodeNumber)

        // Then
        assertNull(next)
    }
}
