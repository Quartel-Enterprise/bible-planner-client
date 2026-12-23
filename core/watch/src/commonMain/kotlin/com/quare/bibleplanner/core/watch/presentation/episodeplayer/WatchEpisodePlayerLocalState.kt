package com.quare.bibleplanner.core.watch.presentation.episodeplayer

internal data class WatchEpisodePlayerLocalState(
    val episodeNumber: Int,
    val request: WatchEpisodeRequest,
    val isCaptionShown: Boolean,
    val countdownSeconds: Int?,
)
