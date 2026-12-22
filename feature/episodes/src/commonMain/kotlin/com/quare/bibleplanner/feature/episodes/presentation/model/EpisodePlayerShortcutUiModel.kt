package com.quare.bibleplanner.feature.episodes.presentation.model

// Why: a shortcut with the keys that do it, named as EpisodePlayerShortcut's defaultKeys are.
data class EpisodePlayerShortcutUiModel(
    val shortcut: EpisodePlayerShortcut,
    val keys: List<String>,
)
