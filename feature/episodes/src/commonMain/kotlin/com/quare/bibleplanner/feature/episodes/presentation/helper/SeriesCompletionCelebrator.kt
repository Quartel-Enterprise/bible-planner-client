package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.core.episodes.domain.usecase.MarkSeriesCelebrated
import com.quare.bibleplanner.core.episodes.domain.usecase.ObserveCelebratedEpisodeCount
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.SeriesProgressSummaryModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged

/*
 * Why: a series is celebrated once for the episodes it had when every one was heard, so the celebration doesn't
 * come back on each visit, and episodes published later earn a new one once they are heard too. It stays pending
 * until a screen showed it, so one that doesn't draw it yet (or wasn't open) never uses up the celebration. The series
 * screen and the player both draw it, from the same count, so whichever shows it first uses it up for the other.
 */
internal class SeriesCompletionCelebrator(
    private val observeCelebratedEpisodeCount: ObserveCelebratedEpisodeCount,
    private val markSeriesCelebrated: MarkSeriesCelebrated,
    private val trackEvent: TrackEvent,
    private val shownCelebrations: ShownSeriesCelebrations,
) {
    fun observeCelebratedCount(bookId: BookId): Flow<Int?> = combine(
        observeCelebratedEpisodeCount(bookId),
        shownCelebrations.observe(bookId),
    ) { saved, shown ->
        saved?.let { count ->
            shownCelebrations.dropReached(
                bookId = bookId,
                savedEpisodeCount = count,
            )
        }
        listOfNotNull(saved, shown).maxOrNull()
    }.distinctUntilChanged()

    fun findPendingCelebrationOrNull(
        summary: SeriesProgressSummaryModel,
        celebratedEpisodeCount: Int?,
    ): Int? = summary.episodeCount.takeIf { count -> summary.isCompleted && count > (celebratedEpisodeCount ?: 0) }

    suspend fun markShown(
        bookId: BookId,
        episodeCount: Int,
        source: String,
    ) {
        shownCelebrations.add(
            bookId = bookId,
            episodeCount = episodeCount,
        )
        markSeriesCelebrated(
            bookId = bookId,
            episodeCount = episodeCount,
        )
        trackEvent(
            name = AnalyticsEventNames.EPISODE_SERIES_COMPLETED,
            params = mapOf(
                AnalyticsParams.BOOK_ID to bookId.name.lowercase(),
                AnalyticsParams.EPISODE_COUNT to episodeCount,
                AnalyticsParams.SOURCE to source,
            ),
        )
    }
}
