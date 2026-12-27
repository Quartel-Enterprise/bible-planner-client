package com.quare.bibleplanner.windows.bridge.screen.episodes

import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerShortcut
import kotlinx.serialization.Serializable

// Why: the keys are named as EpisodePlayerShortcut's defaultKeys are.
@Serializable
internal data class PlayerShortcutState(
    val shortcut: EpisodePlayerShortcut,
    val keys: List<String>,
)
