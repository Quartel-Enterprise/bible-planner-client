package com.quare.bibleplanner.core.episodes.domain.resolver

import com.quare.bibleplanner.core.episodes.domain.model.ContinueEpisodeKind
import com.quare.bibleplanner.core.episodes.domain.model.ContinueEpisodeModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeProgressModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSeriesProgressModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSuggestionModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSuggestionReason
import com.quare.bibleplanner.core.episodes.domain.model.isFree
import com.quare.bibleplanner.core.episodes.domain.model.isLocked
import com.quare.bibleplanner.core.model.book.BookId

/*
 * Why: what the Episodes tab offers first, among every series, where ContinueEpisodeSelector goes on with a single one.
 * Only an episode the person can play is offered: the one heard partway, the next of the series heard last, the book
 * their plan reads, then the first one left. A series is given in canonical order.
 */
class EpisodeSuggestionSelector(
    private val continueSelector: ContinueEpisodeSelector,
) {
    fun findSuggestionOrNull(
        seriesProgress: List<EpisodeSeriesProgressModel>,
        isPro: Boolean,
        planBookIds: List<BookId>,
    ): EpisodeSuggestionModel? {
        val playableSeries = if (isPro) seriesProgress else seriesProgress.map { bookSeries -> bookSeries.filterFree() }
        val hasHeardAnything = seriesProgress.any { bookSeries -> bookSeries.isHeard() }
        val continuation = findContinuationOrNull(seriesProgress)
        val (episode, reason) = findPlayableOrNull(
            playableSeries = playableSeries,
            continuation = continuation?.takeUnless { it.episode.isLocked(isPro) },
            planBookIds = planBookIds,
            hasHeardAnything = hasHeardAnything,
        ) ?: findLockedOrNull(
            seriesProgress = seriesProgress,
            continuation = continuation,
            hasHeardAnything = hasHeardAnything,
        ) ?: return null
        return EpisodeSuggestionModel(
            episode = episode,
            reason = reason,
            hasHeardAnything = hasHeardAnything,
            proContinuation = continuation?.takeIf { it.episode.isLocked(isPro) && !episode.episode.isLocked(isPro) },
        )
    }

    private fun findPlayableOrNull(
        playableSeries: List<EpisodeSeriesProgressModel>,
        continuation: ContinueEpisodeModel?,
        planBookIds: List<BookId>,
        hasHeardAnything: Boolean,
    ): Pair<ContinueEpisodeModel, EpisodeSuggestionReason>? {
        val next = continueSelector.findContinueEpisodeOrNull(playableSeries) ?: return null
        if (next.kind == ContinueEpisodeKind.CONTINUE) return next to EpisodeSuggestionReason.CONTINUE
        if (continuation != null) return continuation to EpisodeSuggestionReason.UP_NEXT
        findPlanEpisodeOrNull(
            playableSeries = playableSeries,
            planBookIds = planBookIds,
        )?.let { planEpisode -> return planEpisode to EpisodeSuggestionReason.READING_PLAN }
        return next to next.kind.toReason(hasHeardAnything)
    }

    // Why: with nothing free published, a single locked episode still shows, where the person left off when they did.
    private fun findLockedOrNull(
        seriesProgress: List<EpisodeSeriesProgressModel>,
        continuation: ContinueEpisodeModel?,
        hasHeardAnything: Boolean,
    ): Pair<ContinueEpisodeModel, EpisodeSuggestionReason>? {
        val next = continueSelector.findContinueEpisodeOrNull(seriesProgress) ?: return null
        val episode = if (next.kind == ContinueEpisodeKind.CONTINUE) next else continuation ?: next
        return episode to episode.kind.toReason(hasHeardAnything)
    }

    private fun ContinueEpisodeKind.toReason(hasHeardAnything: Boolean): EpisodeSuggestionReason = when (this) {
        ContinueEpisodeKind.CONTINUE -> EpisodeSuggestionReason.CONTINUE

        ContinueEpisodeKind.START ->
            if (hasHeardAnything) EpisodeSuggestionReason.UP_NEXT else EpisodeSuggestionReason.START

        ContinueEpisodeKind.LISTEN_AGAIN -> EpisodeSuggestionReason.LISTEN_AGAIN
    }

    /*
     * Why: where the series heard last goes on: the episode it stopped partway, the next one after the last finished, or
     * the first one skipped when that was the series' last.
     */
    private fun findContinuationOrNull(seriesProgress: List<EpisodeSeriesProgressModel>): ContinueEpisodeModel? {
        val bookSeries = seriesProgress
            .mapNotNull { bookSeries ->
                bookSeries
                    .getHeardProgress()
                    .maxOfOrNull(EpisodeProgressModel::updatedAtEpochMillis)
                    ?.let { heardAtEpochMillis -> bookSeries to heardAtEpochMillis }
            }.maxByOrNull { (_, heardAtEpochMillis) -> heardAtEpochMillis }
            ?.first
            ?: return null
        val started = continueSelector
            .findContinueEpisodeOrNull(listOf(bookSeries))
            ?.takeIf { episode -> episode.kind == ContinueEpisodeKind.CONTINUE }
        return started ?: findNextAfterLastFinishedOrNull(bookSeries)
    }

    private fun findNextAfterLastFinishedOrNull(bookSeries: EpisodeSeriesProgressModel): ContinueEpisodeModel? {
        val lastFinished = bookSeries
            .getHeardProgress()
            .filter(EpisodeProgressModel::isFinished)
            .maxByOrNull(EpisodeProgressModel::updatedAtEpochMillis)
            ?: return null
        val finishedNumbers = bookSeries.progress.getFinishedNumbers()
        val unfinished = bookSeries.series.episodes
            .filter { episode -> episode.number !in finishedNumbers }
            .sortedBy(EpisodeModel::number)
        val next = unfinished.firstOrNull { episode -> episode.number > lastFinished.episode }
            ?: unfinished.firstOrNull()
        return next?.let { episode ->
            ContinueEpisodeModel(
                bookId = bookSeries.series.bookId,
                episode = episode,
                kind = ContinueEpisodeKind.START,
                language = null,
            )
        }
    }

    private fun findPlanEpisodeOrNull(
        playableSeries: List<EpisodeSeriesProgressModel>,
        planBookIds: List<BookId>,
    ): ContinueEpisodeModel? = planBookIds.firstNotNullOfOrNull { bookId ->
        playableSeries
            .find { bookSeries -> bookSeries.series.bookId == bookId }
            ?.let { bookSeries -> continueSelector.findContinueEpisodeOrNull(listOf(bookSeries)) }
            ?.takeIf { episode -> episode.kind == ContinueEpisodeKind.START }
    }

    private fun EpisodeSeriesProgressModel.filterFree(): EpisodeSeriesProgressModel = copy(
        series = series.copy(episodes = series.episodes.filter { episode -> episode.isFree }),
    )
}
