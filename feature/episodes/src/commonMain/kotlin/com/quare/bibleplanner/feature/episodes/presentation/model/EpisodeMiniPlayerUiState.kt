package com.quare.bibleplanner.feature.episodes.presentation.model

/*
 * Why: player is null while no episode plays, episodes are switched off, the episode player shows, or a chapter holds
 * the audio, which hides the mini player.
 */
data class EpisodeMiniPlayerUiState(
    val player: EpisodeMiniPlayerUiModel?,
)
