package com.quare.bibleplanner.core.episodes.domain.model

/*
 * Why: hasHeardAnything is false until a first episode is heard, even partway, while the tab still explains itself.
 * proContinuation is where the last series heard goes on, when only Pro can play it: beside an episode the person can
 * play, never in its place.
 */
data class EpisodeSuggestionModel(
    val episode: ContinueEpisodeModel,
    val reason: EpisodeSuggestionReason,
    val hasHeardAnything: Boolean,
    val proContinuation: ContinueEpisodeModel?,
)
