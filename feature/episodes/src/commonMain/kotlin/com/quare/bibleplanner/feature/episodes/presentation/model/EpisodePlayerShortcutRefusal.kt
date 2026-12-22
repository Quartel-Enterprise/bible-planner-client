package com.quare.bibleplanner.feature.episodes.presentation.model

sealed interface EpisodePlayerShortcutRefusal {
    // Why: a key with Ctrl, Alt or Command, or one like Tab, which stay the system's.
    data object Unsupported : EpisodePlayerShortcutRefusal

    // Why: a key of a shortcut that can't be changed.
    data class Reserved(
        val key: String,
    ) : EpisodePlayerShortcutRefusal

    // Why: another shortcut's key, which the person can take from it.
    data class Conflict(
        val key: String,
        val shortcut: EpisodePlayerShortcut,
    ) : EpisodePlayerShortcutRefusal
}
