package com.quare.bibleplanner.core.episodes.domain.resolver

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSuggestionModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSuggestionReason
import com.quare.bibleplanner.core.episodes.testing.episode
import com.quare.bibleplanner.core.episodes.testing.seriesProgress
import com.quare.bibleplanner.core.model.book.BookId
import kotlin.test.Test
import kotlin.test.assertEquals

internal class EpisodeSuggestionSelectorEdgeCasesTest {
    private val selector = EpisodeSuggestionSelector(ContinueEpisodeSelector())

    @Test
    fun `GIVEN an unpublished episode finished last WHEN selecting with Pro THEN goes on after the published one`() {
        // Given
        val series = listOf(
            seriesProgress(
                bookId = BookId.GEN,
                episodes = listOf(episode(0)),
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
                        episode = 9,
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
            fromTheStart(
                bookId = BookId.JHN,
                number = 1,
            ),
            suggestion?.episode,
        )
    }

    @Test
    fun `GIVEN the last episode finished with others skipped WHEN selecting THEN goes on with the first skipped`() {
        // Given
        val series = listOf(
            seriesProgress(
                bookId = BookId.GEN,
                episodes = listOf(episode(0)),
            ),
            seriesProgress(
                bookId = BookId.JHN,
                episodes = listOf(episode(0), episode(1), episode(2)),
                progress = listOf(
                    finished(
                        episode = 0,
                        savedAt = 10,
                    ),
                    finished(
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
            fromTheStart(
                bookId = BookId.JHN,
                number = 1,
            ),
            suggestion?.episode,
        )
    }

    @Test
    fun `GIVEN Pro lost and nothing free published WHEN selecting THEN offers only where the last series goes on`() {
        // Given
        val series = listOf(
            seriesProgress(
                bookId = BookId.GEN,
                episodes = listOf(episode(1), episode(2)),
            ),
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
        assertEquals(
            EpisodeSuggestionModel(
                episode = fromTheStart(
                    bookId = BookId.RUT,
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
    fun `GIVEN a locked episode heard partway and another series finished later WHEN selecting THEN lists one lock`() {
        // Given
        val series = listOf(
            seriesProgress(
                bookId = BookId.GEN,
                episodes = listOf(episode(1), episode(2)),
                progress = listOf(
                    partway(
                        episode = 1,
                        savedAt = 10,
                    ),
                ),
            ),
            seriesProgress(
                bookId = BookId.RUT,
                episodes = listOf(episode(1), episode(2)),
                progress = listOf(
                    finished(
                        episode = 1,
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
                    number = 1,
                ),
                reason = EpisodeSuggestionReason.CONTINUE,
                hasHeardAnything = true,
                proContinuation = null,
            ),
            suggestion,
        )
    }
}
