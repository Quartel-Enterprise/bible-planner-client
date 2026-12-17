package com.quare.bibleplanner.feature.episodes.presentation.mapper

import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackSessionModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackStatusModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadKeyModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadsModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeProgressModel
import com.quare.bibleplanner.core.episodes.domain.model.isNearEpisodeEnd
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeLanguagePicker
import com.quare.bibleplanner.feature.episodes.presentation.helper.isLocked
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeRowContextModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeRowDownload
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeRowPlayback
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeRowUiModel
import kotlin.time.Duration.Companion.seconds

internal class EpisodeRowMapper(
    private val languagePicker: EpisodeLanguagePicker,
) {
    fun toRow(
        episode: EpisodeModel,
        context: EpisodeRowContextModel,
    ): EpisodeRowUiModel {
        val language = languagePicker.findLanguageOrNull(
            episode = episode,
            appLanguage = context.appLanguage,
        )
        val details = language?.let(episode.languages::get)
        val isFinished = context.progress.any { progress -> progress.episode == episode.number && progress.isFinished }
        return EpisodeRowUiModel(
            number = episode.number,
            title = details?.title.orEmpty(),
            thumbnailUrl = details?.thumbnailUrl,
            firstChapter = episode.chapters.minOrNull(),
            lastChapter = episode.chapters.maxOrNull(),
            durationMinutes = details?.durationSeconds?.let(::toMinutes) ?: 0,
            progressPercent = calculateProgressPercent(
                episode = episode,
                progress = context.progress,
                language = language,
            ),
            isFinished = isFinished,
            isLocked = episode.isLocked(context.isPro),
            playback = context.session.toPlayback(
                bookId = context.bookId,
                episode = episode,
            ),
            download = toDownload(
                key = language?.let { downloadLanguage ->
                    EpisodeDownloadKeyModel(
                        bookId = context.bookId,
                        episode = episode.number,
                        language = downloadLanguage,
                    )
                },
                downloads = context.downloads,
            ),
        )
    }

    // Why: an episode downloads in the language its row plays, the one its title is shown in.
    private fun toDownload(
        key: EpisodeDownloadKeyModel?,
        downloads: EpisodeDownloadsModel,
    ): EpisodeRowDownload {
        if (!downloads.isSupported || key == null) return EpisodeRowDownload.Hidden
        downloads.progressByKey[key]?.let { fraction ->
            return EpisodeRowDownload.Downloading((fraction * FULL_PERCENT).toInt().coerceIn(0, FULL_PERCENT))
        }
        return if (downloads.downloads.any { download -> download.key == key }) {
            EpisodeRowDownload.Downloaded
        } else {
            EpisodeRowDownload.NotDownloaded
        }
    }

    // Why: progress in the language that plays goes first; otherwise the latest saved in any language stands in.
    fun calculateProgressPercent(
        episode: EpisodeModel,
        progress: List<EpisodeProgressModel>,
        language: Language?,
    ): Int {
        val episodeProgress = progress.filter { saved -> saved.episode == episode.number }
        if (episodeProgress.any(EpisodeProgressModel::isFinished)) return FULL_PERCENT
        val saved = episodeProgress.find { entry -> entry.language == language }
            ?: episodeProgress.maxByOrNull(EpisodeProgressModel::updatedAtEpochMillis)
            ?: return 0
        val durationSeconds = episode.languages[saved.language]?.durationSeconds ?: return 0
        if (durationSeconds <= 0) return 0
        // Why: a saved position at the very end (an episode unmarked after it ended) starts over when played.
        if (isNearEpisodeEnd(
                position = saved.positionSeconds.seconds,
                duration = durationSeconds.seconds,
            )
        ) {
            return 0
        }
        return (saved.positionSeconds * FULL_PERCENT / durationSeconds).toInt().coerceIn(0, FULL_PERCENT)
    }

    // Why: rounded up, so a short episode reads "1 min" rather than "0 min".
    private fun toMinutes(durationSeconds: Int): Int = (durationSeconds + SECONDS_PER_MINUTE - 1) / SECONDS_PER_MINUTE

    private fun EpisodePlaybackSessionModel?.toPlayback(
        bookId: BookId,
        episode: EpisodeModel,
    ): EpisodeRowPlayback {
        if (this == null || this.bookId != bookId || this.episode != episode.number) return EpisodeRowPlayback.NONE
        return when (status) {
            EpisodePlaybackStatusModel.PREPARING -> EpisodeRowPlayback.LOADING
            EpisodePlaybackStatusModel.PLAYING -> EpisodeRowPlayback.PLAYING
            EpisodePlaybackStatusModel.PAUSED, EpisodePlaybackStatusModel.INTERRUPTED -> EpisodeRowPlayback.PAUSED
            EpisodePlaybackStatusModel.FINISHED, EpisodePlaybackStatusModel.UNAVAILABLE -> EpisodeRowPlayback.NONE
        }
    }

    private companion object {
        const val FULL_PERCENT = 100
        const val SECONDS_PER_MINUTE = 60
    }
}
