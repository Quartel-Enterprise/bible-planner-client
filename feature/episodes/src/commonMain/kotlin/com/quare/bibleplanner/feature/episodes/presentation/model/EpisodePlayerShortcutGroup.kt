package com.quare.bibleplanner.feature.episodes.presentation.model

// Why: the headings the list of shortcuts groups them under, in this order.
enum class EpisodePlayerShortcutGroup {
    PLAYBACK,
    PICTURE_AND_SOUND,
    ;

    val key: String
        get() = name.lowercase()
}
