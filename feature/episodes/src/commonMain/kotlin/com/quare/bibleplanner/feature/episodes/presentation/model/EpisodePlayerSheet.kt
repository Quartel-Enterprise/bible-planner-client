package com.quare.bibleplanner.feature.episodes.presentation.model

enum class EpisodePlayerSheet {
    SUBTITLES,
    AUDIO_LANGUAGE,
    SPEED,
    SLEEP_TIMER,
    ;

    val key: String
        get() = name.lowercase()
}
