package com.quare.bibleplanner.feature.episodes.presentation.mapper

import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackSessionModel
import com.quare.bibleplanner.core.episodes.domain.resolver.TimelineResolver
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeMiniPlayerUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerStatus
import kotlin.time.Duration
import kotlin.time.DurationUnit

internal class EpisodeMiniPlayerUiModelMapper(
    private val timelineResolver: TimelineResolver,
) {
    /*
     * Why: position is the player's live one, which moves between the session's own, coarser updates. Audio only
     * draws no picture, so no scene is looked up for it, and each UI draws its stage's audio-only mark instead.
     */
    fun map(
        session: EpisodePlaybackSessionModel,
        position: Duration,
        isAudioOnly: Boolean,
    ): EpisodeMiniPlayerUiModel {
        val shownPosition = position.coerceIn(Duration.ZERO, session.duration)
        val status = session.status.toPlayerStatus()
        return EpisodeMiniPlayerUiModel(
            bookId = session.bookId,
            episodeNumber = session.episode,
            title = session.title,
            seriesTitle = session.seriesTitle,
            scenes = session.media
                ?.timeline
                ?.takeUnless { isAudioOnly }
                ?.let { timeline ->
                    timelineResolver.getScenesAt(
                        timeline = timeline,
                        seconds = shownPosition.toDouble(DurationUnit.SECONDS),
                    )
                }.orEmpty(),
            isAudioOnly = isAudioOnly,
            thumbnailUrl = session.media
                ?.thumbnail
                ?.url,
            status = status,
            progress = when {
                status == EpisodePlayerStatus.FAILED -> null
                session.duration > Duration.ZERO -> (shownPosition / session.duration).toFloat()
                else -> 0f
            },
        )
    }
}
