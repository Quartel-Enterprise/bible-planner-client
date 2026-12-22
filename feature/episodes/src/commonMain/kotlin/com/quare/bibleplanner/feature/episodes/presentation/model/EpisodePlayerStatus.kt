package com.quare.bibleplanner.feature.episodes.presentation.model

// Why: an interrupted episode draws as a paused one, so the screens tell apart only what they show differently.
enum class EpisodePlayerStatus {
    LOADING,
    PLAYING,
    PAUSED,
    ENDED,
    FAILED,
}

// Why: nothing to skip in while the episode loads or after it failed.
val EpisodePlayerStatus.canSkip: Boolean
    get() = this != EpisodePlayerStatus.FAILED && this != EpisodePlayerStatus.LOADING
