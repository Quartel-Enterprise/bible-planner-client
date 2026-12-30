package com.quare.bibleplanner.core.watch.presentation.episodeplayer

// Why: isNextRefused is apart from the request, since this episode goes on playing under the refusal.
internal data class WatchEpisodePlayerLocalState(
    val episodeNumber: Int,
    val request: WatchEpisodeRequest,
    val isCaptionShown: Boolean,
    val countdownSeconds: Int?,
    val isNextRefused: Boolean,
)
