package com.quare.bibleplanner.core.chapterlistening.domain.model

import kotlin.time.Duration

// Why: a chapter's system player moves by verses with next and previous, an episode's skips back and forth in time.
sealed interface NowPlayingNavigationModel {
    data object Tracks : NowPlayingNavigationModel

    data class Skip(
        val interval: Duration,
    ) : NowPlayingNavigationModel
}
