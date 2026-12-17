package com.quare.bibleplanner.core.episodes.domain.model

import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

// Why: a position this close to the end starts the episode over, so it neither resumes nor counts as heard partway.
private val endMargin: Duration = 5.seconds

fun isNearEpisodeEnd(
    position: Duration,
    duration: Duration,
): Boolean = position >= duration - endMargin

// Why: a saved position at the end (an episode unmarked after it ended) is not heard partway; it starts over.
fun EpisodeProgressModel.isAtEndOf(episode: EpisodeModel): Boolean {
    val durationSeconds = episode.languages[language]?.durationSeconds ?: return false
    return isNearEpisodeEnd(
        position = positionSeconds.seconds,
        duration = durationSeconds.seconds,
    )
}
