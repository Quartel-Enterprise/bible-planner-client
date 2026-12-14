package com.quare.bibleplanner.feature.episodes.presentation.model

/*
 * Why: what only this screen holds; episodeNumber moves on from the route's when the next episode plays here, and
 * hasCheckedPlayback turns once the screen made sure its episode plays, so an episode missing after it is stopped.
 * endedHereEpisodeNumber is the episode seen ending on this screen, and celebratedHereEpisodeCount the series'
 * celebration closed on it.
 */
internal data class EpisodePlayerLocalStateModel(
    val episodeNumber: Int,
    val mode: EpisodePlayerMode,
    val isSubtitlesEnabled: Boolean,
    val isSpeakerNameShown: Boolean,
    val openSheet: EpisodePlayerSheet?,
    val countdownSeconds: Int?,
    val hasCheckedPlayback: Boolean,
    val endedHereEpisodeNumber: Int?,
    val celebratedHereEpisodeCount: Int?,
)
