package com.quare.bibleplanner.feature.episodes.presentation.model

// Why: SETTINGS is the gear's root, from which the speed, audio language and sleep timer sheets open; SHORTCUTS lists the keys.
enum class EpisodePlayerSheet {
    SETTINGS,
    AUDIO_LANGUAGE,
    SPEED,
    SLEEP_TIMER,
    SHORTCUTS,
    ;

    val key: String
        get() = name.lowercase()
}
