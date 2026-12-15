package com.quare.bibleplanner.feature.episodes.presentation.model

enum class EpisodeSpeedChangeSource {
    PRESET,
    STEP,
    SLIDER,
    ;

    val key: String
        get() = name.lowercase()
}
