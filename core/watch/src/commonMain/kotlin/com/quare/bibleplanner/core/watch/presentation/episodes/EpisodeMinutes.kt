package com.quare.bibleplanner.core.watch.presentation.episodes

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeLanguageDetailsModel

private const val SECONDS_PER_MINUTE = 60

// Why: rounded up, as on the phone, so an episode of 40 seconds doesn't read as 0 min.
internal fun EpisodeLanguageDetailsModel.calculateMinutes(): Int =
    (durationSeconds + SECONDS_PER_MINUTE - 1) / SECONDS_PER_MINUTE
