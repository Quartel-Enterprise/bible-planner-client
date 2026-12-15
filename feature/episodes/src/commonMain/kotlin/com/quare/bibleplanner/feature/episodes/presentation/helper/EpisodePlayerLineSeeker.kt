package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.core.chapterlistening.domain.episode.EpisodePlaybackController
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackSessionModel
import com.quare.bibleplanner.core.episodes.domain.resolver.TimelineResolver
import kotlin.time.Duration.Companion.seconds

// Why: a transcript line and a part of "In this episode" both play from the start of a line of the episode on screen.
internal class EpisodePlayerLineSeeker(
    private val playbackController: EpisodePlaybackController,
    private val timelineResolver: TimelineResolver,
) {
    fun seekToLine(
        session: EpisodePlaybackSessionModel?,
        lineNumber: Int,
    ) {
        val timeline = session?.media?.timeline ?: return
        val start = timelineResolver.startOfLine(
            timeline = timeline,
            lineNumber = lineNumber,
        ) ?: return
        playbackController.seekTo(start.seconds)
    }
}
