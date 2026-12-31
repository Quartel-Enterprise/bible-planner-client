package com.quare.bibleplanner.feature.episodes.presentation.model

// Why: the player's switches that outlast its screen, kept together by EpisodePlayerSavedSettings.
sealed interface EpisodePlayerSavedSwitchUiEvent : EpisodePlayerSavedUiEvent {
    val isEnabled: Boolean
}
