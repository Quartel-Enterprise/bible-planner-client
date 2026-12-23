package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSeriesModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSeriesProgressModel
import com.quare.bibleplanner.core.episodes.domain.model.SeriesProgressSummaryModel
import com.quare.bibleplanner.core.episodes.domain.resolver.SeriesProgressSummarizer
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.episodes.episode
import com.quare.bibleplanner.feature.episodes.progress
import com.quare.bibleplanner.feature.episodes.seriesProgress
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

internal class SeriesProgressSummarizerTest {
    private val summarizer = SeriesProgressSummarizer()
    private val sixteenEpisodes = (0 until 16).map(::episode)

    @Test
    fun `GIVEN one of sixteen episodes finished WHEN summarizing THEN rounds the percent down`() {
        // Given
        val seriesProgress = seriesProgress(
            bookId = BookId.GEN,
            episodes = sixteenEpisodes,
            progress = listOf(
                progress(
                    episode = 3,
                    isFinished = true,
                ),
            ),
        )

        // When
        val summary = summarizer.calculateSummary(seriesProgress)

        // Then
        assertEquals(
            SeriesProgressSummaryModel(
                listenedCount = 1,
                episodeCount = 16,
                percent = 6,
                isCompleted = false,
            ),
            summary,
        )
    }

    @Test
    fun `GIVEN an episode finished in two languages WHEN summarizing THEN counts it once`() {
        // Given
        val seriesProgress = seriesProgress(
            bookId = BookId.GEN,
            episodes = listOf(episode(0), episode(1)),
            progress = listOf(
                progress(
                    episode = 1,
                    language = Language.ENGLISH,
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
        val summary = summarizer.calculateSummary(seriesProgress)

        // Then
        assertEquals(
            SeriesProgressSummaryModel(
                listenedCount = 1,
                episodeCount = 2,
                percent = 50,
                isCompleted = false,
            ),
            summary,
        )
    }

    @Test
    fun `GIVEN an episode only started WHEN summarizing THEN does not count it as listened`() {
        // Given
        val seriesProgress = seriesProgress(
            bookId = BookId.GEN,
            episodes = listOf(episode(0), episode(1)),
            progress = listOf(
                progress(
                    episode = 0,
                    positionSeconds = 500.0,
                ),
            ),
        )

        // When
        val summary = summarizer.calculateSummary(seriesProgress)

        // Then
        assertEquals(0, summary.listenedCount)
    }

    @Test
    fun `GIVEN an episode finished that is not published WHEN summarizing THEN does not count it`() {
        // Given
        val seriesProgress = seriesProgress(
            bookId = BookId.GEN,
            episodes = listOf(episode(0), episode(1)),
            progress = listOf(
                progress(
                    episode = 7,
                    isFinished = true,
                ),
            ),
        )

        // When
        val summary = summarizer.calculateSummary(seriesProgress)

        // Then
        assertEquals(
            SeriesProgressSummaryModel(
                listenedCount = 0,
                episodeCount = 2,
                percent = 0,
                isCompleted = false,
            ),
            summary,
        )
    }

    @Test
    fun `GIVEN a series announcing more episodes than published WHEN summarizing THEN counts the published ones`() {
        // Given
        val seriesProgress = EpisodeSeriesProgressModel(
            series = EpisodeSeriesModel(
                bookId = BookId.GEN,
                episodeCount = 20,
                parts = emptyList(),
                episodes = listOf(episode(0), episode(1)),
                coverUrl = null,
            ),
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
        val summary = summarizer.calculateSummary(seriesProgress)

        // Then
        assertEquals(
            SeriesProgressSummaryModel(
                listenedCount = 2,
                episodeCount = 2,
                percent = 100,
                isCompleted = true,
            ),
            summary,
        )
    }

    @Test
    fun `GIVEN every episode finished each in another language WHEN summarizing THEN the series is completed`() {
        // Given
        val seriesProgress = seriesProgress(
            bookId = BookId.GEN,
            episodes = listOf(episode(0), episode(1), episode(2)),
            progress = listOf(
                progress(
                    episode = 0,
                    language = Language.ENGLISH,
                    isFinished = true,
                ),
                progress(
                    episode = 1,
                    language = Language.PORTUGUESE_BRAZIL,
                    isFinished = true,
                ),
                progress(
                    episode = 2,
                    language = Language.SPANISH,
                    isFinished = true,
                ),
            ),
        )

        // When
        val summary = summarizer.calculateSummary(seriesProgress)

        // Then
        assertEquals(
            SeriesProgressSummaryModel(
                listenedCount = 3,
                episodeCount = 3,
                percent = 100,
                isCompleted = true,
            ),
            summary,
        )
    }

    @Test
    fun `GIVEN the last episode only started WHEN summarizing THEN the series is not completed`() {
        // Given
        val seriesProgress = seriesProgress(
            bookId = BookId.GEN,
            episodes = listOf(episode(0), episode(1)),
            progress = listOf(
                progress(
                    episode = 0,
                    isFinished = true,
                ),
                progress(
                    episode = 1,
                    positionSeconds = 599.0,
                ),
            ),
        )

        // When
        val summary = summarizer.calculateSummary(seriesProgress)

        // Then
        assertFalse(summary.isCompleted)
    }

    @Test
    fun `GIVEN a series with no episodes WHEN summarizing THEN the percent is zero`() {
        // Given
        val seriesProgress = seriesProgress(
            bookId = BookId.GEN,
            episodes = emptyList(),
        )

        // When
        val summary = summarizer.calculateSummary(seriesProgress)

        // Then
        assertEquals(
            SeriesProgressSummaryModel(
                listenedCount = 0,
                episodeCount = 0,
                percent = 0,
                isCompleted = false,
            ),
            summary,
        )
    }
}
