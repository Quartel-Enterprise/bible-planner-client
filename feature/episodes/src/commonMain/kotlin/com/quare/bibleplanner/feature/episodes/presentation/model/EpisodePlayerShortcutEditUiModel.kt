package com.quare.bibleplanner.feature.episodes.presentation.model

// Why: the key being changed, null for an empty slot; refusal is why the last key pressed for it wasn't taken.
data class EpisodePlayerShortcutEditUiModel(
    val shortcut: EpisodePlayerShortcut,
    val key: String?,
    val refusal: EpisodePlayerShortcutRefusal?,
)
