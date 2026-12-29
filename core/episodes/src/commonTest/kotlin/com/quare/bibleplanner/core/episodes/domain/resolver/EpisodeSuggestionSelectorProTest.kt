package com.quare.bibleplanner.core.episodes.domain.resolver

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSeriesProgressModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSuggestionModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSuggestionReason
import com.quare.bibleplanner.core.episodes.testing.episode
import com.quare.bibleplanner.core.episodes.testing.seriesProgress
import com.quare.bibleplanner.core.model.book.BookId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class EpisodeSuggestionSelectorProTest {
    private val selector = EpisodeSuggestionSelector(ContinueEpisodeSelector())

    @Test
    fun `GIVEN Pro and an older episode heard partway WHEN selecting THEN it goes on before the series heard last`() {
        // Given
        val series = listOf(
            seriesProgress(
                bookId = BookId.GEN,
                episodes = listOf(episode(0), episode(1), episode(2), episode(3)),
                progress = listOf(
                    partway(
                        episode = 2,
                        savedAt = 10,
                    ),
                ),
            ),
            seriesProgress(
                bookId = BookId.JHN,
                episodes = listOf(episode(0), episode(1), episode(2), episode(3), episode(4)),
                progress = listOf(
                    finished(
                        episode = 0,
                        savedAt = 50,
                    ),
                ),
            ),
        )

        // When
        val suggestion = selector.findSuggestionOrNull(
            seriesProgress = series,
            isPro = true,
            planBookIds = listOf(BookId.EXO),
        )

        // Then
        assertEquals(
            EpisodeSuggestionModel(
                episode = whereItStopped(
                    bookId = BookId.GEN,
                    number = 2,
                ),
                reason = EpisodeSuggestionReason.CONTINUE,
                hasHeardAnything = true,
                proContinuation = null,
            ),
            suggestion,
        )
    }

    @Test
    fun `GIVEN Pro and two episodes heard partway WHEN selecting THEN the one saved last goes on`() {
        // Given
        val series = listOf(
            seriesProgress(
                bookId = BookId.GEN,
                episodes = listOf(episode(0), episode(1), episode(2), episode(3)),
                progress = listOf(
                    partway(
                        episode = 1,
                        savedAt = 10,
                    ),
                ),
            ),
            seriesProgress(
                bookId = BookId.JHN,
                episodes = listOf(episode(0), episode(1), episode(2), episode(3), episode(4)),
                progress = listOf(
                    partway(
                        episode = 2,
                        savedAt = 50,
                    ),
                ),
            ),
        )

        // When
        val suggestion = selector.findSuggestionOrNull(
            seriesProgress = series,
            isPro = true,
            planBookIds = emptyList(),
        )

        // Then
        assertEquals(
            EpisodeSuggestionModel(
                episode = whereItStopped(
                    bookId = BookId.JHN,
                    number = 2,
                ),
                reason = EpisodeSuggestionReason.CONTINUE,
                hasHeardAnything = true,
                proContinuation = null,
            ),
            suggestion,
        )
    }

    @Test
    fun `GIVEN Pro and John heard up to episode 3 WHEN selecting THEN John 4 is up next before the plan and Genesis`() {
        // Given
        val series = listOf(
            seriesProgress(
                bookId = BookId.GEN,
                episodes = listOf(episode(0), episode(1), episode(2), episode(3)),
            ),
            seriesProgress(
                bookId = BookId.EXO,
                episodes = listOf(episode(0), episode(1), episode(2), episode(3)),
            ),
            seriesProgress(
                bookId = BookId.JHN,
                episodes = listOf(episode(0), episode(1), episode(2), episode(3), episode(4)),
                progress = listOf(
                    finished(
                        episode = 0,
                        savedAt = 10,
                    ),
                    finished(
                        episode = 1,
                        savedAt = 20,
                    ),
                    finished(
                        episode = 2,
                        savedAt = 30,
                    ),
                    finished(
                        episode = 3,
                        savedAt = 40,
                    ),
                ),
            ),
        )

        // When
        val suggestion = selector.findSuggestionOrNull(
            seriesProgress = series,
            isPro = true,
            planBookIds = listOf(BookId.EXO),
        )

        // Then
        assertEquals(
            EpisodeSuggestionModel(
                episode = fromTheStart(
                    bookId = BookId.JHN,
                    number = 4,
                ),
                reason = EpisodeSuggestionReason.UP_NEXT,
                hasHeardAnything = true,
                proContinuation = null,
            ),
            suggestion,
        )
    }

    @Test
    fun `GIVEN Pro and the later book heard first WHEN selecting THEN the series saved last goes on`() {
        // Given
        val series = listOf(
            seriesProgress(
                bookId = BookId.GEN,
                episodes = listOf(episode(0), episode(1), episode(2), episode(3)),
                progress = listOf(
                    finished(
                        episode = 0,
                        savedAt = 90,
                    ),
                ),
            ),
            seriesProgress(
                bookId = BookId.JHN,
                episodes = listOf(episode(0), episode(1), episode(2), episode(3), episode(4)),
                progress = listOf(
                    finished(
                        episode = 0,
                        savedAt = 10,
                    ),
                    finished(
                        episode = 1,
                        savedAt = 20,
                    ),
                ),
            ),
        )

        // When
        val suggestion = selector.findSuggestionOrNull(
            seriesProgress = series,
            isPro = true,
            planBookIds = emptyList(),
        )

        // Then
        assertEquals(
            EpisodeSuggestionModel(
                episode = fromTheStart(
                    bookId = BookId.GEN,
                    number = 1,
                ),
                reason = EpisodeSuggestionReason.UP_NEXT,
                hasHeardAnything = true,
                proContinuation = null,
            ),
            suggestion,
        )
    }

    @Test
    fun `GIVEN Pro and the earlier book heard first WHEN selecting THEN the series saved last goes on`() {
        // Given
        val series = listOf(
            seriesProgress(
                bookId = BookId.GEN,
                episodes = listOf(episode(0), episode(1), episode(2), episode(3)),
                progress = listOf(
                    finished(
                        episode = 0,
                        savedAt = 10,
                    ),
                ),
            ),
            seriesProgress(
                bookId = BookId.JHN,
                episodes = listOf(episode(0), episode(1), episode(2), episode(3), episode(4)),
                progress = listOf(
                    finished(
                        episode = 0,
                        savedAt = 90,
                    ),
                ),
            ),
        )

        // When
        val suggestion = selector.findSuggestionOrNull(
            seriesProgress = series,
            isPro = true,
            planBookIds = emptyList(),
        )

        // Then
        assertEquals(
            EpisodeSuggestionModel(
                episode = fromTheStart(
                    bookId = BookId.JHN,
                    number = 1,
                ),
                reason = EpisodeSuggestionReason.UP_NEXT,
                hasHeardAnything = true,
                proContinuation = null,
            ),
            suggestion,
        )
    }

    @Test
    fun `GIVEN Pro and an episode after the last finished already heard WHEN selecting THEN it is skipped`() {
        // Given
        val series = listOf(
            seriesProgress(
                bookId = BookId.GEN,
                episodes = listOf(episode(3), episode(2), episode(1), episode(0)),
                progress = listOf(
                    finished(
                        episode = 1,
                        savedAt = 10,
                    ),
                    finished(
                        episode = 0,
                        savedAt = 20,
                    ),
                ),
            ),
        )

        // When
        val suggestion = selector.findSuggestionOrNull(
            seriesProgress = series,
            isPro = true,
            planBookIds = emptyList(),
        )

        // Then
        assertEquals(
            EpisodeSuggestionModel(
                episode = fromTheStart(
                    bookId = BookId.GEN,
                    number = 2,
                ),
                reason = EpisodeSuggestionReason.UP_NEXT,
                hasHeardAnything = true,
                proContinuation = null,
            ),
            suggestion,
        )
    }

    @Test
    fun `GIVEN Pro and the series heard last over WHEN selecting THEN a book of the plan comes next`() {
        // Given
        val series = listOf(
            seriesProgress(
                bookId = BookId.GEN,
                episodes = listOf(episode(0), episode(1), episode(2), episode(3)),
            ),
            seriesProgress(
                bookId = BookId.EXO,
                episodes = listOf(episode(0), episode(1), episode(2), episode(3)),
            ),
            seriesProgress(
                bookId = BookId.JHN,
                episodes = listOf(episode(0), episode(1)),
                progress = listOf(
                    finished(
                        episode = 0,
                        savedAt = 10,
                    ),
                    finished(
                        episode = 1,
                        savedAt = 20,
                    ),
                ),
            ),
        )

        // When
        val suggestion = selector.findSuggestionOrNull(
            seriesProgress = series,
            isPro = true,
            planBookIds = listOf(BookId.EXO),
        )

        // Then
        assertEquals(
            EpisodeSuggestionModel(
                episode = fromTheStart(
                    bookId = BookId.EXO,
                    number = 0,
                ),
                reason = EpisodeSuggestionReason.READING_PLAN,
                hasHeardAnything = true,
                proContinuation = null,
            ),
            suggestion,
        )
    }

    @Test
    fun `GIVEN Pro and the series heard last over without a plan WHEN selecting THEN the first book left is up next`() {
        // Given
        val series = listOf(
            seriesProgress(
                bookId = BookId.GEN,
                episodes = listOf(episode(0), episode(1), episode(2), episode(3)),
            ),
            seriesProgress(
                bookId = BookId.JHN,
                episodes = listOf(episode(0), episode(1)),
                progress = listOf(
                    finished(
                        episode = 0,
                        savedAt = 10,
                    ),
                    finished(
                        episode = 1,
                        savedAt = 20,
                    ),
                ),
            ),
        )

        // When
        val suggestion = selector.findSuggestionOrNull(
            seriesProgress = series,
            isPro = true,
            planBookIds = emptyList(),
        )

        // Then
        assertEquals(
            EpisodeSuggestionModel(
                episode = fromTheStart(
                    bookId = BookId.GEN,
                    number = 0,
                ),
                reason = EpisodeSuggestionReason.UP_NEXT,
                hasHeardAnything = true,
                proContinuation = null,
            ),
            suggestion,
        )
    }

    @Test
    fun `GIVEN Pro and a book of the plan with no introduction WHEN selecting THEN its first episode is offered`() {
        // Given
        val series = listOf(
            seriesProgress(
                bookId = BookId.GEN,
                episodes = listOf(episode(0), episode(1), episode(2), episode(3)),
            ),
            seriesProgress(
                bookId = BookId.RUT,
                episodes = listOf(episode(1), episode(2)),
            ),
        )

        // When
        val suggestion = selector.findSuggestionOrNull(
            seriesProgress = series,
            isPro = true,
            planBookIds = listOf(BookId.RUT),
        )

        // Then
        assertEquals(
            EpisodeSuggestionModel(
                episode = fromTheStart(
                    bookId = BookId.RUT,
                    number = 1,
                ),
                reason = EpisodeSuggestionReason.READING_PLAN,
                hasHeardAnything = false,
                proContinuation = null,
            ),
            suggestion,
        )
    }

    @Test
    fun `GIVEN Pro and nothing heard without a plan WHEN selecting THEN starts the first episode`() {
        // Given
        val series = listOf(
            seriesProgress(
                bookId = BookId.GEN,
                episodes = listOf(episode(0), episode(1), episode(2), episode(3)),
            ),
            seriesProgress(
                bookId = BookId.JHN,
                episodes = listOf(episode(0), episode(1), episode(2), episode(3), episode(4)),
            ),
        )

        // When
        val suggestion = selector.findSuggestionOrNull(
            seriesProgress = series,
            isPro = true,
            planBookIds = emptyList(),
        )

        // Then
        assertEquals(
            EpisodeSuggestionModel(
                episode = fromTheStart(
                    bookId = BookId.GEN,
                    number = 0,
                ),
                reason = EpisodeSuggestionReason.START,
                hasHeardAnything = false,
                proContinuation = null,
            ),
            suggestion,
        )
    }

    @Test
    fun `GIVEN Pro and every episode heard WHEN selecting THEN listens again to the first one`() {
        // Given
        val series = listOf(
            seriesProgress(
                bookId = BookId.GEN,
                episodes = listOf(episode(0), episode(1)),
                progress = listOf(
                    finished(
                        episode = 0,
                        savedAt = 10,
                    ),
                    finished(
                        episode = 1,
                        savedAt = 20,
                    ),
                ),
            ),
            seriesProgress(
                bookId = BookId.RUT,
                episodes = listOf(episode(1)),
                progress = listOf(
                    finished(
                        episode = 1,
                        savedAt = 30,
                    ),
                ),
            ),
        )

        // When
        val suggestion = selector.findSuggestionOrNull(
            seriesProgress = series,
            isPro = true,
            planBookIds = listOf(BookId.RUT),
        )

        // Then
        assertEquals(
            EpisodeSuggestionModel(
                episode = onceAgain(
                    bookId = BookId.GEN,
                    number = 0,
                ),
                reason = EpisodeSuggestionReason.LISTEN_AGAIN,
                hasHeardAnything = true,
                proContinuation = null,
            ),
            suggestion,
        )
    }

    @Test
    fun `GIVEN no series WHEN selecting THEN returns null`() {
        // Given
        val series = emptyList<EpisodeSeriesProgressModel>()

        // When
        val suggestion = selector.findSuggestionOrNull(
            seriesProgress = series,
            isPro = true,
            planBookIds = listOf(BookId.GEN),
        )

        // Then
        assertNull(suggestion)
    }
}
