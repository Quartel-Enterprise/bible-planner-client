package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackSessionModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackStatusModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.feature.episodes.domain.model.BookSeriesModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeAnalyticsSources
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerInputModel
import kotlinx.coroutines.flow.Flow

/*
 * Why: the player celebrates the series only once the episode on screen ended, so opening the player of a series
 * finished elsewhere leaves the celebration to the series screen. The count closed on the player counts as celebrated
 * until the synced one catches up, so the celebration doesn't come back meanwhile.
 */
internal class EpisodePlayerCelebration(
    private val celebrator: SeriesCompletionCelebrator,
    private val progressSummarizer: SeriesProgressSummarizer,
) {
    fun observeCelebratedCount(bookId: BookId): Flow<Int?> = celebrator.observeCelebratedCount(bookId)

    fun findPendingCelebrationOrNull(
        session: EpisodePlaybackSessionModel?,
        input: EpisodePlayerInputModel?,
        bookId: BookId,
        episodeNumber: Int,
        celebratedHereEpisodeCount: Int?,
    ): Int? {
        val hasEnded = session != null &&
            session.bookId == bookId &&
            session.episode == episodeNumber &&
            session.status == EpisodePlaybackStatusModel.FINISHED
        val seriesProgress = (input?.bookSeries as? BookSeriesModel.Loaded)?.seriesProgress
        if (!hasEnded || seriesProgress == null) return null
        return celebrator.findPendingCelebrationOrNull(
            summary = progressSummarizer.calculateSummary(seriesProgress),
            celebratedEpisodeCount = maxOf(
                input.celebratedEpisodeCount ?: 0,
                celebratedHereEpisodeCount ?: 0,
            ),
        )
    }

    suspend fun markShown(
        bookId: BookId,
        episodeCount: Int,
    ) {
        celebrator.markShown(
            bookId = bookId,
            episodeCount = episodeCount,
            source = EpisodeAnalyticsSources.EPISODE_PLAYER,
        )
    }
}
