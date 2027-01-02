package com.quare.bibleplanner.windows.bridge.screen.episodes

import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerShortcut
import kotlinx.serialization.Serializable

// Why: the keys are named as EpisodePlayerShortcut's defaultKeys are. skippedSeconds is null for a key that doesn't skip.
@Serializable
internal data class PlayerShortcutState(
    val shortcut: EpisodePlayerShortcut,
    val keys: List<String>,
    val skippedSeconds: Int?,
)
