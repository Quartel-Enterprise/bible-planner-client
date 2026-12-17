package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeProgressModel
import com.quare.bibleplanner.core.episodes.domain.model.isNearEpisodeEnd
import com.quare.bibleplanner.feature.episodes.domain.model.EpisodeSeriesProgressModel
import com.quare.bibleplanner.feature.episodes.presentation.model.ContinueEpisodeKind
import com.quare.bibleplanner.feature.episodes.presentation.model.ContinueEpisodeModel
import kotlin.time.Duration.Companion.seconds

/*
 * Why: the episode last heard partway (not at its very end, which starts over) goes on first; with none, the first
 * one not heard to the end starts; once every episode was heard, the first one plays again. A series is given in
 * canonical order, so ties go to the earlier book.
 */
internal class ContinueEpisodeSelector {
    fun findContinueEpisodeOrNull(seriesProgress: List<EpisodeSeriesProgressModel>): ContinueEpisodeModel? =
        findLatestStartedOrNull(seriesProgress)
            ?: findFirstUnfinishedOrNull(seriesProgress)
            ?: findFirstEpisodeOrNull(seriesProgress)

    private fun findLatestStartedOrNull(seriesProgress: List<EpisodeSeriesProgressModel>): ContinueEpisodeModel? =
        seriesProgress
            .flatMap { bookSeries ->
                val finishedNumbers = getFinishedNumbers(bookSeries.progress)
                bookSeries.progress
                    .filter { progress ->
                        !progress.isFinished && progress.positionSeconds > 0 && progress.episode !in finishedNumbers
                    }.mapNotNull { progress ->
                        bookSeries.series.episodes
                            .find { episode -> episode.number == progress.episode }
                            ?.takeUnless { episode -> progress.isAtEnd(episode) }
                            ?.let { episode ->
                                progress.updatedAtEpochMillis to ContinueEpisodeModel(
                                    bookId = bookSeries.series.bookId,
                                    episode = episode,
                                    kind = ContinueEpisodeKind.CONTINUE,
                                    language = progress.language,
                                )
                            }
                    }
            }.maxByOrNull { (updatedAtEpochMillis, _) -> updatedAtEpochMillis }
            ?.second

    private fun findFirstUnfinishedOrNull(seriesProgress: List<EpisodeSeriesProgressModel>): ContinueEpisodeModel? =
        seriesProgress.firstNotNullOfOrNull { bookSeries ->
            val finishedNumbers = getFinishedNumbers(bookSeries.progress)
            getSortedEpisodes(bookSeries)
                .firstOrNull { episode -> episode.number !in finishedNumbers }
                ?.let { episode ->
                    ContinueEpisodeModel(
                        bookId = bookSeries.series.bookId,
                        episode = episode,
                        kind = ContinueEpisodeKind.START,
                        language = null,
                    )
                }
        }

    private fun findFirstEpisodeOrNull(seriesProgress: List<EpisodeSeriesProgressModel>): ContinueEpisodeModel? =
        seriesProgress.firstNotNullOfOrNull { bookSeries ->
            getSortedEpisodes(bookSeries).firstOrNull()?.let { episode ->
                ContinueEpisodeModel(
                    bookId = bookSeries.series.bookId,
                    episode = episode,
                    kind = ContinueEpisodeKind.LISTEN_AGAIN,
                    language = null,
                )
            }
        }

    private fun EpisodeProgressModel.isAtEnd(episode: EpisodeModel): Boolean {
        val durationSeconds = episode.languages[language]?.durationSeconds ?: return false
        return isNearEpisodeEnd(
            position = positionSeconds.seconds,
            duration = durationSeconds.seconds,
        )
    }

    private fun getFinishedNumbers(progress: List<EpisodeProgressModel>): Set<Int> = progress
        .filter(EpisodeProgressModel::isFinished)
        .map(EpisodeProgressModel::episode)
        .toSet()

    private fun getSortedEpisodes(bookSeries: EpisodeSeriesProgressModel): List<EpisodeModel> =
        bookSeries.series.episodes.sortedBy(EpisodeModel::number)
}
