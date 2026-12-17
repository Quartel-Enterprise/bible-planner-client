package com.quare.bibleplanner.feature.episodes.presentation.model

/*
 * Why: player is null while no episode plays, episodes are unavailable, the episode player shows, or a chapter holds
 * the audio, which hides the mini player. placement is where its video rests, kept while it hides.
 */
data class EpisodeMiniPlayerUiState(
    val player: EpisodeMiniPlayerUiModel?,
    val placement: EpisodeMiniPlayerPlacement,
)
