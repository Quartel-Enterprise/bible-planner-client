package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackSessionModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.feature.episodes.domain.model.BookSeriesModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeAnalyticsSources
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerInputModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerLocalStateModel
import kotlinx.coroutines.flow.Flow

/*
 * Why: the player celebrates the series only once it saw the episode on screen end, which its ViewModel tells it, so a
 * series finished elsewhere is left to the series screen. The count closed on the player counts as celebrated until
 * the synced one catches up, so the celebration doesn't come back meanwhile.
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
        local: EpisodePlayerLocalStateModel,
    ): Int? {
        val hasEndedHere = local.endedHereEpisodeNumber == local.episodeNumber &&
            session.hasEnded(
                bookId = bookId,
                episodeNumber = local.episodeNumber,
            )
        val seriesProgress = (input?.bookSeries as? BookSeriesModel.Loaded)?.seriesProgress
        if (!hasEndedHere || seriesProgress == null) return null
        return celebrator.findPendingCelebrationOrNull(
            summary = progressSummarizer.calculateSummary(seriesProgress),
            celebratedEpisodeCount = maxOf(
                input.celebratedEpisodeCount ?: 0,
                local.celebratedHereEpisodeCount ?: 0,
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
