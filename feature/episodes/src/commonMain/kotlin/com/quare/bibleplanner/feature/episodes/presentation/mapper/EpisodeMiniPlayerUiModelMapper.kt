package com.quare.bibleplanner.feature.episodes.presentation.mapper

import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackSessionModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeArtworkUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeMiniPlayerUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerStatus
import kotlin.time.Duration

internal class EpisodeMiniPlayerUiModelMapper {
    fun map(session: EpisodePlaybackSessionModel): EpisodeMiniPlayerUiModel {
        val position = session.position.coerceIn(Duration.ZERO, session.duration)
        val status = session.status.toPlayerStatus()
        return EpisodeMiniPlayerUiModel(
            bookId = session.bookId,
            episodeNumber = session.episode,
            title = session.title,
            seriesTitle = session.seriesTitle,
            artwork = session.media
                ?.timeline
                ?.scenes
                ?.firstOrNull()
                ?.let { scene ->
                    EpisodeArtworkUiModel(
                        imageUrl = scene.imageUrl,
                        cacheKey = scene.imageCacheKey,
                    )
                },
            status = status,
            progress = when {
                status == EpisodePlayerStatus.FAILED -> null
                session.duration > Duration.ZERO -> (position / session.duration).toFloat()
                else -> 0f
            },
            remainingSeconds = (session.duration - position).inWholeSeconds.toInt(),
        )
    }
}
