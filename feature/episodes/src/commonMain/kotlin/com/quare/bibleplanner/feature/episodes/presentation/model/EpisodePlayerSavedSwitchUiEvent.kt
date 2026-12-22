package com.quare.bibleplanner.feature.episodes.presentation.model

// Why: the player's switches kept on the device, saved together by EpisodePlayerSavedSettings.
sealed interface EpisodePlayerSavedSwitchUiEvent : EpisodePlayerUiEvent {
    val isEnabled: Boolean
}
