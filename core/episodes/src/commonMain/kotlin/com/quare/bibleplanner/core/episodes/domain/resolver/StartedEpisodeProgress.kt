package com.quare.bibleplanner.core.episodes.domain.resolver

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeProgressModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSeriesProgressModel
import com.quare.bibleplanner.core.episodes.domain.model.isAtEndOf

/*
 * Why: what counts as heard partway: an episode heard to the end in any language is done in all of them, and one
 * stopped at its very end starts over.
 */
fun EpisodeSeriesProgressModel.getStartedProgress(): List<EpisodeProgressModel> {
    val finishedNumbers = progress.getFinishedNumbers()
    return progress.filter { episodeProgress ->
        val episode = series.episodes.find { episode -> episode.number == episodeProgress.episode }
        episode != null &&
            episodeProgress.positionSeconds > 0 &&
            episodeProgress.episode !in finishedNumbers &&
            !episodeProgress.isAtEndOf(episode)
    }
}

internal fun List<EpisodeProgressModel>.getFinishedNumbers(): Set<Int> = this
    .filter(EpisodeProgressModel::isFinished)
    .map(EpisodeProgressModel::episode)
    .toSet()
