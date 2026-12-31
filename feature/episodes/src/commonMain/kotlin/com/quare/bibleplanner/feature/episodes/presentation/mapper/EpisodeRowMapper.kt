package com.quare.bibleplanner.feature.episodes.presentation.mapper

import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackSessionModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackStatusModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadKeyModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadsModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeProgressModel
import com.quare.bibleplanner.core.episodes.domain.model.calculateMinutes
import com.quare.bibleplanner.core.episodes.domain.model.isLocked
import com.quare.bibleplanner.core.episodes.domain.resolver.EpisodeLanguagePicker
import com.quare.bibleplanner.core.episodes.domain.resolver.findStartedOrNull
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeRowContextModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeRowDownload
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeRowPlayback
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeRowUiModel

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
            firstChapter = episode.chapters?.first,
            lastChapter = episode.chapters?.last,
            durationMinutes = details?.calculateMinutes() ?: 0,
            progressPercent = calculateProgressPercent(
                episode = episode,
                progress = context.progress,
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

    // Why: an episode downloads in the language its row is shown in, even when it goes on in the one it was heard in.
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

    // Why: the place the episode goes on from when it is opened, in whichever language it was last heard.
    fun calculateProgressPercent(
        episode: EpisodeModel,
        progress: List<EpisodeProgressModel>,
    ): Int {
        if (progress.any { saved -> saved.episode == episode.number && saved.isFinished }) return FULL_PERCENT
        val saved = progress.findStartedOrNull(episode) ?: return 0
        val durationSeconds = episode.languages[saved.language]?.durationSeconds ?: return 0
        if (durationSeconds <= 0) return 0
        return (saved.positionSeconds * FULL_PERCENT / durationSeconds).toInt().coerceIn(0, FULL_PERCENT)
    }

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
    }
}
