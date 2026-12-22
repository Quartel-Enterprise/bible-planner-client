package com.quare.bibleplanner.feature.episodes.presentation.model

/*
 * Why: a shortcut with the keys that do it, named as EpisodePlayerShortcut's defaultKeys are; empty once another shortcut
 * took them. emptySlotCount is how many of its keys were taken, which the list offers to fill.
 */
data class EpisodePlayerShortcutUiModel(
    val shortcut: EpisodePlayerShortcut,
    val keys: List<String>,
) {
    val emptySlotCount: Int
        get() = (shortcut.defaultKeys.size - keys.size).coerceAtLeast(0)

    val isChanged: Boolean
        get() = keys.toSet() != shortcut.defaultKeys.toSet()
}
