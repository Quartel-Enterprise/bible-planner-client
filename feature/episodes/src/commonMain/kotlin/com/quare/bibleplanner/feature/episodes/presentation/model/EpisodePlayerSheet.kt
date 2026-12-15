package com.quare.bibleplanner.feature.episodes.presentation.model

// Why: SETTINGS is the gear's root, from which the speed, subtitles, audio language and sleep timer sheets open.
enum class EpisodePlayerSheet {
    SETTINGS,
    SUBTITLES,
    AUDIO_LANGUAGE,
    SPEED,
    SLEEP_TIMER,
    ;

    val key: String
        get() = name.lowercase()
}
