package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSeriesProgressModel
import com.quare.bibleplanner.core.episodes.domain.resolver.SeriesProgressSummarizer
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.coroutines.ApplicationScope
import com.quare.bibleplanner.feature.episodes.domain.model.BookSeriesModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeAnalyticsSources
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeEndingModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerInputModel
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

/*
 * Why: the player celebrates the series only once it saw the episode on screen end, which its ViewModel tells it, so a
 * series finished elsewhere is left to the series screen. The count closed on the player counts as celebrated until
 * the synced one catches up, so the celebration doesn't come back meanwhile.
 */
internal class EpisodePlayerCelebration(
    private val celebrator: SeriesCompletionCelebrator,
    private val progressSummarizer: SeriesProgressSummarizer,
    private val applicationScope: ApplicationScope,
) {
    fun observeCelebratedCount(bookId: BookId): Flow<Int?> = celebrator.observeCelebratedCount(bookId)

    fun findPendingCelebrationOrNull(
        ending: EpisodeEndingModel,
        input: EpisodePlayerInputModel?,
        bookId: BookId,
        episodeNumber: Int,
        celebratedHereEpisodeCount: Int?,
    ): Int? {
        val seriesProgress = findEndedHereSeriesOrNull(
            ending = ending,
            input = input,
            bookId = bookId,
            episodeNumber = episodeNumber,
        ) ?: return null
        return celebrator.findPendingCelebrationOrNull(
            summary = progressSummarizer.calculateSummary(seriesProgress),
            celebratedEpisodeCount = input?.findCelebratedCount(celebratedHereEpisodeCount),
        )
    }

    /*
     * Why: the next episode's countdown waits for the celebration, and also while the episode that ended here, the
     * last one the series lacked, isn't counted as heard yet: its progress is saved a moment after it ends.
     */
    fun isCountdownHeld(
        ending: EpisodeEndingModel,
        input: EpisodePlayerInputModel?,
        bookId: BookId,
        episodeNumber: Int,
        celebratedHereEpisodeCount: Int?,
    ): Boolean {
        val seriesProgress = findEndedHereSeriesOrNull(
            ending = ending,
            input = input,
            bookId = bookId,
            episodeNumber = episodeNumber,
        ) ?: return false
        return celebrator.findPendingCelebrationOrNull(
            summary = progressSummarizer.calculateSummaryWithHeard(
                seriesProgress = seriesProgress,
                episodeNumber = episodeNumber,
            ),
            celebratedEpisodeCount = input?.findCelebratedCount(celebratedHereEpisodeCount),
        ) != null
    }

    // Why: the person often closes the player right after the celebration, which must still be saved and counted.
    fun markShown(
        bookId: BookId,
        episodeCount: Int,
    ) {
        // Why: undispatched, so the other screens count it as celebrated before this returns.
        applicationScope.launch(start = CoroutineStart.UNDISPATCHED) {
            celebrator.markShown(
                bookId = bookId,
                episodeCount = episodeCount,
                source = EpisodeAnalyticsSources.EPISODE_PLAYER,
            )
        }
    }

    private fun findEndedHereSeriesOrNull(
        ending: EpisodeEndingModel,
        input: EpisodePlayerInputModel?,
        bookId: BookId,
        episodeNumber: Int,
    ): EpisodeSeriesProgressModel? {
        val hasEndedHere = ending.endedHereEpisodeNumber == episodeNumber &&
            ending.playback.session.hasEnded(
                bookId = bookId,
                episodeNumber = episodeNumber,
            )
        return (input?.bookSeries as? BookSeriesModel.Loaded)?.seriesProgress?.takeIf { hasEndedHere }
    }

    private fun EpisodePlayerInputModel.findCelebratedCount(celebratedHereEpisodeCount: Int?): Int = maxOf(
        celebratedEpisodeCount ?: 0,
        celebratedHereEpisodeCount ?: 0,
    )
}
