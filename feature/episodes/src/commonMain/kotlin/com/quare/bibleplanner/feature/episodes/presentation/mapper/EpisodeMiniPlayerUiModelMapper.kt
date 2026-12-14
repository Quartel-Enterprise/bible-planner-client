package com.quare.bibleplanner.feature.episodes.presentation.mapper

import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackSessionModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeArtworkUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeMiniPlayerUiModel
import kotlin.time.Duration

internal class EpisodeMiniPlayerUiModelMapper {
    fun map(session: EpisodePlaybackSessionModel): EpisodeMiniPlayerUiModel {
        val position = session.position.coerceIn(Duration.ZERO, session.duration)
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
            status = session.status.toPlayerStatus(),
            progress = if (session.duration > Duration.ZERO) (position / session.duration).toFloat() else 0f,
            elapsedSeconds = position.inWholeSeconds.toInt(),
            remainingSeconds = (session.duration - position).inWholeSeconds.toInt(),
        )
    }
}
