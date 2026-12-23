package com.quare.bibleplanner.core.episodes.domain.model

private const val SECONDS_PER_MINUTE = 60

// Why: rounded up, so an episode of 40 seconds reads "1 min" rather than "0 min".
fun EpisodeLanguageDetailsModel.calculateMinutes(): Int =
    (durationSeconds + SECONDS_PER_MINUTE - 1) / SECONDS_PER_MINUTE
