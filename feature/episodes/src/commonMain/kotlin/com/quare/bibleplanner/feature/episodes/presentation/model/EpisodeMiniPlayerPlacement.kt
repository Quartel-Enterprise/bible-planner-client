package com.quare.bibleplanner.feature.episodes.presentation.model

/*
 * Why: where the episode's video rests, as YouTube's mini player: in a corner of the room the screen leaves it, or,
 * flung past a side, docked there as a small tab (isDocked) on the corner's side and height while the episode goes on.
 */
data class EpisodeMiniPlayerPlacement(
    val corner: EpisodeMiniPlayerCorner,
    val isDocked: Boolean,
)
