package com.quare.bibleplanner.core.episodes.domain.resolver

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeProgressModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSeriesProgressModel
import com.quare.bibleplanner.core.episodes.domain.model.isAtEndOf
import com.quare.bibleplanner.core.episodes.domain.model.publishedEpisodeNumbers
import com.quare.bibleplanner.core.utils.locale.Language

/*
 * Why: what counts as heard partway: an episode heard to the end in any language is done in all of them, one stopped at
 * its very end starts over, and a place in a language it is no longer recorded in has nothing to go on with.
 */
fun EpisodeSeriesProgressModel.getStartedProgress(): List<EpisodeProgressModel> {
    val finishedNumbers = progress.getFinishedNumbers()
    return progress.filter { episodeProgress ->
        val episode = series.episodes.find { episode -> episode.number == episodeProgress.episode }
        episode != null &&
            episodeProgress.episode !in finishedNumbers &&
            episodeProgress.isPartwayOf(episode)
    }
}

/*
 * Why: where an episode heard partway goes on: the place it was last heard at, among the languages it is still recorded
 * in. Null when it starts from the beginning.
 */
fun List<EpisodeProgressModel>.findStartedOrNull(episode: EpisodeModel): EpisodeProgressModel? {
    val episodeProgress = filter { progress -> progress.episode == episode.number }
    if (episodeProgress.any(EpisodeProgressModel::isFinished)) return null
    return episodeProgress
        .filter { progress -> progress.isPartwayOf(episode) }
        .maxByOrNull(EpisodeProgressModel::updatedAtEpochMillis)
}

/*
 * Why: a place is saved for the language it was heard in, so an episode opened in another one would start over. Every
 * list asks for this language first; only a share link doesn't, since it carries its own.
 */
fun EpisodeSeriesProgressModel.findHeardLanguageOrNull(episodeNumber: Int): Language? = series.episodes
    .find { episode -> episode.number == episodeNumber }
    ?.let(progress::findStartedOrNull)
    ?.language

private fun EpisodeProgressModel.isPartwayOf(episode: EpisodeModel): Boolean =
    language in episode.languages && positionSeconds > 0 && !isAtEndOf(episode)

internal fun List<EpisodeProgressModel>.getFinishedNumbers(): Set<Int> = this
    .filter(EpisodeProgressModel::isFinished)
    .map(EpisodeProgressModel::episode)
    .toSet()

/*
 * Why: every place a published episode was ever heard, one marked as not listened since included: that is what makes a
 * series started, for its row, the list's filters and the first card alike.
 */
internal fun EpisodeSeriesProgressModel.getHeardProgress(): List<EpisodeProgressModel> {
    val publishedNumbers = publishedEpisodeNumbers
    return progress.filter { episodeProgress ->
        episodeProgress.episode in publishedNumbers &&
            (episodeProgress.isFinished || episodeProgress.positionSeconds > 0)
    }
}

fun EpisodeSeriesProgressModel.isHeard(): Boolean = getHeardProgress().isNotEmpty()
