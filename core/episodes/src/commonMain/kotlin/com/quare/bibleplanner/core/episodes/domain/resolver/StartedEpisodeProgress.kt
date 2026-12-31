package com.quare.bibleplanner.core.episodes.domain.resolver

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadKeyModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeProgressModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSeriesProgressModel
import com.quare.bibleplanner.core.episodes.domain.model.isAtEndOf
import com.quare.bibleplanner.core.episodes.domain.model.publishedEpisodeNumbers
import com.quare.bibleplanner.core.utils.locale.Language

// Why: the place each episode heard partway goes on from, one per episode, as its row in the list has it.
fun EpisodeSeriesProgressModel.getStartedProgress(): List<EpisodeProgressModel> =
    series.episodes.mapNotNull(progress::findStartedOrNull)

/*
 * Why: where an episode heard partway goes on: the place it was last heard at, among the languages it is still recorded
 * in. Null when it starts from the beginning: one heard to the end in any language is done in all of them, even with a
 * later replay stopped partway, and one last stopped at its very end starts over, whatever older place it has in
 * another language.
 */
fun List<EpisodeProgressModel>.findStartedOrNull(episode: EpisodeModel): EpisodeProgressModel? {
    val episodeProgress = filter { progress -> progress.episode == episode.number }
    if (episodeProgress.any(EpisodeProgressModel::isFinished)) return null
    return episodeProgress
        .filter { progress -> progress.language in episode.languages && progress.positionSeconds > 0 }
        .maxByOrNull(EpisodeProgressModel::updatedAtEpochMillis)
        ?.takeUnless { progress -> progress.isAtEndOf(episode) }
}

/*
 * Why: the language a list opens an episode in: the one it was heard in, unless only the app's language is on the
 * device. The list shows that one as downloaded, so it has to play offline. Null when it wasn't heard partway.
 */
fun EpisodeSeriesProgressModel.findLanguageToOpenOrNull(
    episodeNumber: Int,
    appLanguage: Language,
    downloads: List<EpisodeDownloadModel>,
): Language? {
    val heardLanguage = findHeardLanguageOrNull(episodeNumber) ?: return null
    val downloadedLanguages = downloads
        .map(EpisodeDownloadModel::key)
        .filter { key -> key.bookId == series.bookId && key.episode == episodeNumber }
        .map(EpisodeDownloadKeyModel::language)
    return if (appLanguage in downloadedLanguages && heardLanguage !in downloadedLanguages) {
        appLanguage
    } else {
        heardLanguage
    }
}

/*
 * Why: a place is saved for the language it was heard in, so an episode opened in another one would start over. A share
 * link doesn't ask for it, since it carries its own.
 */
fun EpisodeSeriesProgressModel.findHeardLanguageOrNull(episodeNumber: Int): Language? = series.episodes
    .find { episode -> episode.number == episodeNumber }
    ?.let(progress::findStartedOrNull)
    ?.language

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
