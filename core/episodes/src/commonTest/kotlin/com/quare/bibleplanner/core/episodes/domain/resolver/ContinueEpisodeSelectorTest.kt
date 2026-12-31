package com.quare.bibleplanner.core.episodes.domain.resolver

import com.quare.bibleplanner.core.episodes.domain.model.ContinueEpisodeKind
import com.quare.bibleplanner.core.episodes.domain.model.ContinueEpisodeModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSeriesProgressModel
import com.quare.bibleplanner.core.episodes.testing.ENGLISH_DURATION_SECONDS
import com.quare.bibleplanner.core.episodes.testing.episode
import com.quare.bibleplanner.core.episodes.testing.progress
import com.quare.bibleplanner.core.episodes.testing.seriesProgress
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class ContinueEpisodeSelectorTest {
    private val selector = ContinueEpisodeSelector()
    private val episodes = listOf(episode(0), episode(1), episode(2), episode(3))

    @Test
    fun `GIVEN two episodes heard partway WHEN selecting THEN continues the one saved last`() {
        // Given
        val series = seriesProgress(
            bookId = BookId.GEN,
            episodes = episodes,
            progress = listOf(
                progress(
                    episode = 1,
                    positionSeconds = 100.0,
                    updatedAtEpochMillis = 50,
                ),
                progress(
                    episode = 2,
                    positionSeconds = 10.0,
                    updatedAtEpochMillis = 70,
                ),
                progress(
                    episode = 3,
                    positionSeconds = 300.0,
                    updatedAtEpochMillis = 60,
                ),
            ),
        )

        // When
        val continueEpisode = selector.findContinueEpisodeOrNull(listOf(series))

        // Then
        assertEquals(
            ContinueEpisodeModel(
                bookId = BookId.GEN,
                episode = episode(2),
                kind = ContinueEpisodeKind.CONTINUE,
                language = Language.ENGLISH,
            ),
            continueEpisode,
        )
    }

    @Test
    fun `GIVEN the latest place in a language no longer recorded WHEN selecting THEN continues in the one before`() {
        // Given
        val series = seriesProgress(
            bookId = BookId.GEN,
            episodes = episodes,
            progress = listOf(
                progress(
                    episode = 1,
                    language = Language.PORTUGUESE_BRAZIL,
                    positionSeconds = 100.0,
                    updatedAtEpochMillis = 10,
                ),
                progress(
                    episode = 1,
                    language = Language.SPANISH,
                    positionSeconds = 200.0,
                    updatedAtEpochMillis = 90,
                ),
            ),
        )

        // When
        val continueEpisode = selector.findContinueEpisodeOrNull(listOf(series))

        // Then
        assertEquals(Language.PORTUGUESE_BRAZIL, continueEpisode?.language)
    }

    @Test
    fun `GIVEN an episode heard partway but finished in another language WHEN selecting THEN does not continue it`() {
        // Given
        val series = seriesProgress(
            bookId = BookId.GEN,
            episodes = episodes,
            progress = listOf(
                progress(
                    episode = 0,
                    language = Language.ENGLISH,
                    isFinished = true,
                    updatedAtEpochMillis = 10,
                ),
                progress(
                    episode = 0,
                    language = Language.PORTUGUESE_BRAZIL,
                    positionSeconds = 100.0,
                    updatedAtEpochMillis = 20,
                ),
            ),
        )

        // When
        val continueEpisode = selector.findContinueEpisodeOrNull(listOf(series))

        // Then
        assertEquals(
            ContinueEpisodeModel(
                bookId = BookId.GEN,
                episode = episode(1),
                kind = ContinueEpisodeKind.START,
                language = null,
            ),
            continueEpisode,
        )
    }

    @Test
    fun `GIVEN an unfinished progress at the very start WHEN selecting THEN starts the first episode instead`() {
        // Given
        val series = seriesProgress(
            bookId = BookId.GEN,
            episodes = episodes,
            progress = listOf(
                progress(
                    episode = 2,
                    positionSeconds = 0.0,
                    updatedAtEpochMillis = 20,
                ),
            ),
        )

        // When
        val continueEpisode = selector.findContinueEpisodeOrNull(listOf(series))

        // Then
        assertEquals(
            ContinueEpisodeModel(
                bookId = BookId.GEN,
                episode = episode(0),
                kind = ContinueEpisodeKind.START,
                language = null,
            ),
            continueEpisode,
        )
    }

    @Test
    fun `GIVEN an unfinished progress at the very end WHEN selecting THEN starts the first episode instead`() {
        // Given
        val series = seriesProgress(
            bookId = BookId.GEN,
            episodes = episodes,
            progress = listOf(
                progress(
                    episode = 2,
                    positionSeconds = ENGLISH_DURATION_SECONDS.toDouble(),
                    updatedAtEpochMillis = 20,
                ),
            ),
        )

        // When
        val continueEpisode = selector.findContinueEpisodeOrNull(listOf(series))

        // Then
        assertEquals(
            ContinueEpisodeModel(
                bookId = BookId.GEN,
                episode = episode(0),
                kind = ContinueEpisodeKind.START,
                language = null,
            ),
            continueEpisode,
        )
    }

    @Test
    fun `GIVEN a progress of an episode not published WHEN selecting THEN ignores it`() {
        // Given
        val series = seriesProgress(
            bookId = BookId.GEN,
            episodes = episodes,
            progress = listOf(
                progress(
                    episode = 9,
                    positionSeconds = 100.0,
                    updatedAtEpochMillis = 20,
                ),
            ),
        )

        // When
        val continueEpisode = selector.findContinueEpisodeOrNull(listOf(series))

        // Then
        assertEquals(
            ContinueEpisodeModel(
                bookId = BookId.GEN,
                episode = episode(0),
                kind = ContinueEpisodeKind.START,
                language = null,
            ),
            continueEpisode,
        )
    }

    @Test
    fun `GIVEN no progress and episodes out of order WHEN selecting THEN starts the lowest numbered episode`() {
        // Given
        val series = seriesProgress(
            bookId = BookId.GEN,
            episodes = listOf(episode(3), episode(1), episode(2)),
        )

        // When
        val continueEpisode = selector.findContinueEpisodeOrNull(listOf(series))

        // Then
        assertEquals(
            ContinueEpisodeModel(
                bookId = BookId.GEN,
                episode = episode(1),
                kind = ContinueEpisodeKind.START,
                language = null,
            ),
            continueEpisode,
        )
    }

    @Test
    fun `GIVEN the first episodes finished WHEN selecting THEN starts the first one not finished`() {
        // Given
        val series = seriesProgress(
            bookId = BookId.GEN,
            episodes = episodes,
            progress = listOf(
                progress(
                    episode = 0,
                    isFinished = true,
                ),
                progress(
                    episode = 1,
                    isFinished = true,
                ),
            ),
        )

        // When
        val continueEpisode = selector.findContinueEpisodeOrNull(listOf(series))

        // Then
        assertEquals(
            ContinueEpisodeModel(
                bookId = BookId.GEN,
                episode = episode(2),
                kind = ContinueEpisodeKind.START,
                language = null,
            ),
            continueEpisode,
        )
    }

    @Test
    fun `GIVEN every episode finished WHEN selecting THEN listens again to the first episode`() {
        // Given
        val series = seriesProgress(
            bookId = BookId.GEN,
            episodes = listOf(episode(1), episode(0)),
            progress = listOf(
                progress(
                    episode = 0,
                    isFinished = true,
                ),
                progress(
                    episode = 1,
                    language = Language.PORTUGUESE_BRAZIL,
                    isFinished = true,
                ),
            ),
        )

        // When
        val continueEpisode = selector.findContinueEpisodeOrNull(listOf(series))

        // Then
        assertEquals(
            ContinueEpisodeModel(
                bookId = BookId.GEN,
                episode = episode(0),
                kind = ContinueEpisodeKind.LISTEN_AGAIN,
                language = null,
            ),
            continueEpisode,
        )
    }

    @Test
    fun `GIVEN a series with no episodes WHEN selecting THEN returns null`() {
        // Given
        val series = seriesProgress(
            bookId = BookId.GEN,
            episodes = emptyList(),
        )

        // When
        val continueEpisode = selector.findContinueEpisodeOrNull(listOf(series))

        // Then
        assertNull(continueEpisode)
    }

    @Test
    fun `GIVEN no series WHEN selecting THEN returns null`() {
        // Given
        val seriesList = emptyList<EpisodeSeriesProgressModel>()

        // When
        val continueEpisode = selector.findContinueEpisodeOrNull(seriesList)

        // Then
        assertNull(continueEpisode)
    }

    @Test
    fun `GIVEN episodes heard partway in two books WHEN selecting THEN continues the one saved last across books`() {
        // Given
        val genesis = seriesProgress(
            bookId = BookId.GEN,
            episodes = episodes,
            progress = listOf(
                progress(
                    episode = 1,
                    positionSeconds = 100.0,
                    updatedAtEpochMillis = 50,
                ),
            ),
        )
        val exodus = seriesProgress(
            bookId = BookId.EXO,
            episodes = episodes,
            progress = listOf(
                progress(
                    episode = 2,
                    positionSeconds = 100.0,
                    updatedAtEpochMillis = 90,
                ),
            ),
        )

        // When
        val continueEpisode = selector.findContinueEpisodeOrNull(listOf(genesis, exodus))

        // Then
        assertEquals(
            ContinueEpisodeModel(
                bookId = BookId.EXO,
                episode = episode(2),
                kind = ContinueEpisodeKind.CONTINUE,
                language = Language.ENGLISH,
            ),
            continueEpisode,
        )
    }

    @Test
    fun `GIVEN two books with nothing heard partway WHEN selecting THEN starts in the earlier book`() {
        // Given
        val genesis = seriesProgress(
            bookId = BookId.GEN,
            episodes = episodes,
            progress = listOf(
                progress(
                    episode = 0,
                    isFinished = true,
                ),
            ),
        )
        val exodus = seriesProgress(
            bookId = BookId.EXO,
            episodes = episodes,
        )

        // When
        val continueEpisode = selector.findContinueEpisodeOrNull(listOf(genesis, exodus))

        // Then
        assertEquals(
            ContinueEpisodeModel(
                bookId = BookId.GEN,
                episode = episode(1),
                kind = ContinueEpisodeKind.START,
                language = null,
            ),
            continueEpisode,
        )
    }

    @Test
    fun `GIVEN the first book fully heard WHEN selecting across books THEN starts the next book`() {
        // Given
        val genesis = seriesProgress(
            bookId = BookId.GEN,
            episodes = listOf(episode(0)),
            progress = listOf(
                progress(
                    episode = 0,
                    isFinished = true,
                ),
            ),
        )
        val exodus = seriesProgress(
            bookId = BookId.EXO,
            episodes = episodes,
        )

        // When
        val continueEpisode = selector.findContinueEpisodeOrNull(listOf(genesis, exodus))

        // Then
        assertEquals(
            ContinueEpisodeModel(
                bookId = BookId.EXO,
                episode = episode(0),
                kind = ContinueEpisodeKind.START,
                language = null,
            ),
            continueEpisode,
        )
    }

    @Test
    fun `GIVEN every book fully heard WHEN selecting across books THEN listens again in the earlier book`() {
        // Given
        val genesis = seriesProgress(
            bookId = BookId.GEN,
            episodes = listOf(episode(0)),
            progress = listOf(
                progress(
                    episode = 0,
                    isFinished = true,
                ),
            ),
        )
        val exodus = seriesProgress(
            bookId = BookId.EXO,
            episodes = listOf(episode(0)),
            progress = listOf(
                progress(
                    episode = 0,
                    isFinished = true,
                ),
            ),
        )

        // When
        val continueEpisode = selector.findContinueEpisodeOrNull(listOf(genesis, exodus))

        // Then
        assertEquals(
            ContinueEpisodeModel(
                bookId = BookId.GEN,
                episode = episode(0),
                kind = ContinueEpisodeKind.LISTEN_AGAIN,
                language = null,
            ),
            continueEpisode,
        )
    }
}
