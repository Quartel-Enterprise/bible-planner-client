package com.quare.bibleplanner.core.episodes.domain.resolver

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSuggestionModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSuggestionReason
import com.quare.bibleplanner.core.episodes.testing.episode
import com.quare.bibleplanner.core.episodes.testing.seriesProgress
import com.quare.bibleplanner.core.model.book.BookId
import kotlin.test.Test
import kotlin.test.assertEquals

internal class EpisodeSuggestionSelectorWithoutProTest {
    private val selector = EpisodeSuggestionSelector(ContinueEpisodeSelector())

    @Test
    fun `GIVEN no Pro and nothing heard without a plan WHEN selecting THEN starts the first introduction`() {
        // Given
        val series = listOf(
            seriesProgress(
                bookId = BookId.RUT,
                episodes = listOf(episode(1), episode(2)),
            ),
            seriesProgress(
                bookId = BookId.JHN,
                episodes = listOf(episode(0), episode(1), episode(2), episode(3), episode(4)),
            ),
        )

        // When
        val suggestion = selector.findSuggestionOrNull(
            seriesProgress = series,
            isPro = false,
            planBookIds = emptyList(),
        )

        // Then
        assertEquals(
            EpisodeSuggestionModel(
                episode = fromTheStart(
                    bookId = BookId.JHN,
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
    fun `GIVEN no Pro and nothing heard WHEN selecting THEN offers the introduction of the book the plan reads`() {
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
            isPro = false,
            planBookIds = listOf(BookId.JHN),
        )

        // Then
        assertEquals(
            EpisodeSuggestionModel(
                episode = fromTheStart(
                    bookId = BookId.JHN,
                    number = 0,
                ),
                reason = EpisodeSuggestionReason.READING_PLAN,
                hasHeardAnything = false,
                proContinuation = null,
            ),
            suggestion,
        )
    }

    @Test
    fun `GIVEN no Pro and two books in the plan WHEN selecting THEN follows the order of the day`() {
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
            ),
        )

        // When
        val suggestion = selector.findSuggestionOrNull(
            seriesProgress = series,
            isPro = false,
            planBookIds = listOf(BookId.JHN, BookId.EXO),
        )

        // Then
        assertEquals(
            EpisodeSuggestionModel(
                episode = fromTheStart(
                    bookId = BookId.JHN,
                    number = 0,
                ),
                reason = EpisodeSuggestionReason.READING_PLAN,
                hasHeardAnything = false,
                proContinuation = null,
            ),
            suggestion,
        )
    }

    @Test
    fun `GIVEN no Pro and books of the plan heard or all Pro WHEN selecting THEN offers another book of the plan`() {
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
                bookId = BookId.EXO,
                episodes = listOf(episode(0), episode(1), episode(2), episode(3)),
            ),
            seriesProgress(
                bookId = BookId.RUT,
                episodes = listOf(episode(1), episode(2)),
            ),
            seriesProgress(
                bookId = BookId.JHN,
                episodes = listOf(episode(0), episode(1), episode(2), episode(3), episode(4)),
            ),
        )

        // When
        val suggestion = selector.findSuggestionOrNull(
            seriesProgress = series,
            isPro = false,
            planBookIds = listOf(BookId.GEN, BookId.RUT, BookId.JHN),
        )

        // Then
        assertEquals(
            EpisodeSuggestionModel(
                episode = fromTheStart(
                    bookId = BookId.JHN,
                    number = 0,
                ),
                reason = EpisodeSuggestionReason.READING_PLAN,
                hasHeardAnything = true,
                proContinuation = fromTheStart(
                    bookId = BookId.GEN,
                    number = 1,
                ),
            ),
            suggestion,
        )
    }

    @Test
    fun `GIVEN no Pro and a plan with only an all Pro book WHEN selecting THEN starts the first introduction`() {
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
            isPro = false,
            planBookIds = listOf(BookId.RUT),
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
    fun `GIVEN no Pro and a plan book with no series WHEN selecting THEN starts the first introduction`() {
        // Given
        val series = listOf(
            seriesProgress(
                bookId = BookId.GEN,
                episodes = listOf(episode(0), episode(1), episode(2), episode(3)),
            ),
        )

        // When
        val suggestion = selector.findSuggestionOrNull(
            seriesProgress = series,
            isPro = false,
            planBookIds = listOf(BookId.EXO),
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
    fun `GIVEN no Pro and Genesis introduced WHEN selecting THEN another introduction is up next beside Genesis 1`() {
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
                bookId = BookId.EXO,
                episodes = listOf(episode(0), episode(1), episode(2), episode(3)),
            ),
        )

        // When
        val suggestion = selector.findSuggestionOrNull(
            seriesProgress = series,
            isPro = false,
            planBookIds = listOf(BookId.GEN),
        )

        // Then
        assertEquals(
            EpisodeSuggestionModel(
                episode = fromTheStart(
                    bookId = BookId.EXO,
                    number = 0,
                ),
                reason = EpisodeSuggestionReason.UP_NEXT,
                hasHeardAnything = true,
                proContinuation = fromTheStart(
                    bookId = BookId.GEN,
                    number = 1,
                ),
            ),
            suggestion,
        )
    }

    @Test
    fun `GIVEN no Pro and an introduction heard partway WHEN selecting THEN it goes on without a Pro continuation`() {
        // Given
        val series = listOf(
            seriesProgress(
                bookId = BookId.GEN,
                episodes = listOf(episode(0), episode(1), episode(2), episode(3)),
            ),
            seriesProgress(
                bookId = BookId.JHN,
                episodes = listOf(episode(0), episode(1), episode(2), episode(3), episode(4)),
                progress = listOf(
                    partway(
                        episode = 0,
                        savedAt = 10,
                    ),
                ),
            ),
        )

        // When
        val suggestion = selector.findSuggestionOrNull(
            seriesProgress = series,
            isPro = false,
            planBookIds = listOf(BookId.GEN),
        )

        // Then
        assertEquals(
            EpisodeSuggestionModel(
                episode = whereItStopped(
                    bookId = BookId.JHN,
                    number = 0,
                ),
                reason = EpisodeSuggestionReason.CONTINUE,
                hasHeardAnything = true,
                proContinuation = null,
            ),
            suggestion,
        )
    }

    @Test
    fun `GIVEN no Pro and a later series finished after one partway WHEN selecting THEN both are offered`() {
        // Given
        val series = listOf(
            seriesProgress(
                bookId = BookId.GEN,
                episodes = listOf(episode(0), episode(1), episode(2), episode(3)),
                progress = listOf(
                    partway(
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
                        savedAt = 50,
                    ),
                ),
            ),
        )

        // When
        val suggestion = selector.findSuggestionOrNull(
            seriesProgress = series,
            isPro = false,
            planBookIds = emptyList(),
        )

        // Then
        assertEquals(
            EpisodeSuggestionModel(
                episode = whereItStopped(
                    bookId = BookId.GEN,
                    number = 0,
                ),
                reason = EpisodeSuggestionReason.CONTINUE,
                hasHeardAnything = true,
                proContinuation = fromTheStart(
                    bookId = BookId.JHN,
                    number = 1,
                ),
            ),
            suggestion,
        )
    }

    @Test
    fun `GIVEN no Pro and two introductions heard WHEN selecting THEN the Pro continuation is of the one saved last`() {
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
                ),
            ),
        )

        // When
        val suggestion = selector.findSuggestionOrNull(
            seriesProgress = series,
            isPro = false,
            planBookIds = emptyList(),
        )

        // Then
        assertEquals(
            EpisodeSuggestionModel(
                episode = fromTheStart(
                    bookId = BookId.EXO,
                    number = 0,
                ),
                reason = EpisodeSuggestionReason.UP_NEXT,
                hasHeardAnything = true,
                proContinuation = fromTheStart(
                    bookId = BookId.GEN,
                    number = 1,
                ),
            ),
            suggestion,
        )
    }

    @Test
    fun `GIVEN Pro lost in the middle of an episode WHEN selecting THEN offers a free one beside the interrupted`() {
        // Given
        val series = listOf(
            seriesProgress(
                bookId = BookId.GEN,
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
                    partway(
                        episode = 2,
                        savedAt = 20,
                    ),
                ),
            ),
        )

        // When
        val suggestion = selector.findSuggestionOrNull(
            seriesProgress = series,
            isPro = false,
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
                proContinuation = whereItStopped(
                    bookId = BookId.JHN,
                    number = 2,
                ),
            ),
            suggestion,
        )
    }

    @Test
    fun `GIVEN no Pro and the series heard last over WHEN selecting THEN there is no Pro continuation`() {
        // Given
        val series = listOf(
            seriesProgress(
                bookId = BookId.GEN,
                episodes = listOf(episode(0)),
                progress = listOf(
                    finished(
                        episode = 0,
                        savedAt = 10,
                    ),
                ),
            ),
            seriesProgress(
                bookId = BookId.EXO,
                episodes = listOf(episode(0), episode(1), episode(2), episode(3)),
            ),
        )

        // When
        val suggestion = selector.findSuggestionOrNull(
            seriesProgress = series,
            isPro = false,
            planBookIds = emptyList(),
        )

        // Then
        assertEquals(
            EpisodeSuggestionModel(
                episode = fromTheStart(
                    bookId = BookId.EXO,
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
    fun `GIVEN no Pro and every introduction heard WHEN selecting THEN listens again beside the Pro continuation`() {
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
                bookId = BookId.RUT,
                episodes = listOf(episode(1), episode(2)),
            ),
            seriesProgress(
                bookId = BookId.JHN,
                episodes = listOf(episode(0), episode(1), episode(2), episode(3), episode(4)),
                progress = listOf(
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
            isPro = false,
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
                proContinuation = fromTheStart(
                    bookId = BookId.JHN,
                    number = 1,
                ),
            ),
            suggestion,
        )
    }

    @Test
    fun `GIVEN no Pro and only Ruth published WHEN selecting THEN offers its first episode locked`() {
        // Given
        val series = listOf(
            seriesProgress(
                bookId = BookId.RUT,
                episodes = listOf(episode(1), episode(2)),
            ),
        )

        // When
        val suggestion = selector.findSuggestionOrNull(
            seriesProgress = series,
            isPro = false,
            planBookIds = listOf(BookId.RUT),
        )

        // Then
        assertEquals(
            EpisodeSuggestionModel(
                episode = fromTheStart(
                    bookId = BookId.RUT,
                    number = 1,
                ),
                reason = EpisodeSuggestionReason.START,
                hasHeardAnything = false,
                proContinuation = null,
            ),
            suggestion,
        )
    }

    @Test
    fun `GIVEN Pro lost midway with only Ruth published WHEN selecting THEN the locked episode is not repeated`() {
        // Given
        val series = listOf(
            seriesProgress(
                bookId = BookId.RUT,
                episodes = listOf(episode(1), episode(2)),
                progress = listOf(
                    partway(
                        episode = 1,
                        savedAt = 10,
                    ),
                ),
            ),
        )

        // When
        val suggestion = selector.findSuggestionOrNull(
            seriesProgress = series,
            isPro = false,
            planBookIds = emptyList(),
        )

        // Then
        assertEquals(
            EpisodeSuggestionModel(
                episode = whereItStopped(
                    bookId = BookId.RUT,
                    number = 1,
                ),
                reason = EpisodeSuggestionReason.CONTINUE,
                hasHeardAnything = true,
                proContinuation = null,
            ),
            suggestion,
        )
    }

    @Test
    fun `GIVEN Pro lost after an episode with only Ruth published WHEN selecting THEN the reason is not a start`() {
        // Given
        val series = listOf(
            seriesProgress(
                bookId = BookId.RUT,
                episodes = listOf(episode(1), episode(2)),
                progress = listOf(
                    finished(
                        episode = 1,
                        savedAt = 10,
                    ),
                ),
            ),
        )

        // When
        val suggestion = selector.findSuggestionOrNull(
            seriesProgress = series,
            isPro = false,
            planBookIds = emptyList(),
        )

        // Then
        assertEquals(EpisodeSuggestionReason.UP_NEXT, suggestion?.reason)
    }
}
