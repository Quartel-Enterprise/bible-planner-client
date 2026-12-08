package com.quare.bibleplanner.feature.episodes

import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackSessionModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackStatusModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeFailureModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeLanguageDetailsModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeProgressModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSeriesModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSeriesPartModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.episodes.domain.model.EpisodeSeriesProgressModel
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

internal const val ENGLISH_DURATION_SECONDS = 600
internal const val PORTUGUESE_DURATION_SECONDS = 1200

internal fun languageDetails(
    title: String,
    durationSeconds: Int,
): EpisodeLanguageDetailsModel = EpisodeLanguageDetailsModel(
    title = title,
    durationSeconds = durationSeconds,
)

internal fun episode(
    number: Int,
    chapters: List<Int> = listOf(number),
    languages: Map<Language, EpisodeLanguageDetailsModel> = mapOf(
        Language.ENGLISH to languageDetails(
            title = "Episode $number",
            durationSeconds = ENGLISH_DURATION_SECONDS,
        ),
        Language.PORTUGUESE_BRAZIL to languageDetails(
            title = "Episodio $number",
            durationSeconds = PORTUGUESE_DURATION_SECONDS,
        ),
    ),
): EpisodeModel = EpisodeModel(
    number = number,
    chapters = chapters,
    version = 1,
    languages = languages,
)

internal fun progress(
    episode: Int,
    language: Language = Language.ENGLISH,
    positionSeconds: Double = 0.0,
    isFinished: Boolean = false,
    updatedAtEpochMillis: Long = 0,
): EpisodeProgressModel = EpisodeProgressModel(
    episode = episode,
    language = language,
    positionSeconds = positionSeconds,
    isFinished = isFinished,
    updatedAtEpochMillis = updatedAtEpochMillis,
)

internal fun part(
    title: String,
    firstEpisode: Int,
    lastEpisode: Int,
): EpisodeSeriesPartModel = EpisodeSeriesPartModel(
    id = "part-$firstEpisode",
    title = title,
    firstEpisode = firstEpisode,
    lastEpisode = lastEpisode,
)

internal fun series(
    bookId: BookId,
    episodes: List<EpisodeModel>,
    parts: List<EpisodeSeriesPartModel> = emptyList(),
): EpisodeSeriesModel = EpisodeSeriesModel(
    bookId = bookId,
    episodeCount = episodes.size,
    parts = parts,
    episodes = episodes,
)

internal fun seriesProgress(
    bookId: BookId,
    episodes: List<EpisodeModel>,
    progress: List<EpisodeProgressModel> = emptyList(),
    parts: List<EpisodeSeriesPartModel> = emptyList(),
): EpisodeSeriesProgressModel = EpisodeSeriesProgressModel(
    series = series(
        bookId = bookId,
        episodes = episodes,
        parts = parts,
    ),
    progress = progress,
)

internal fun session(
    bookId: BookId,
    episode: Int,
    status: EpisodePlaybackStatusModel,
    failure: EpisodeFailureModel? = null,
    position: Duration = Duration.ZERO,
): EpisodePlaybackSessionModel = EpisodePlaybackSessionModel(
    bookId = bookId,
    episode = episode,
    language = Language.ENGLISH,
    title = "Episode $episode",
    seriesTitle = bookId.name,
    media = null,
    position = position,
    duration = ENGLISH_DURATION_SECONDS.seconds,
    status = status,
    failure = failure,
)
