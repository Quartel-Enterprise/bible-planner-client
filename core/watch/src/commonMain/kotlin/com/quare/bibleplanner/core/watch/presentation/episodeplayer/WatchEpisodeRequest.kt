package com.quare.bibleplanner.core.watch.presentation.episodeplayer

import com.quare.bibleplanner.core.watch.presentation.episodes.WatchEpisodesUnavailableReason

// Why: what happens before the shared player has a session of its own to show.
internal sealed interface WatchEpisodeRequest {
    data object Loading : WatchEpisodeRequest

    data object WaitingForOutput : WatchEpisodeRequest

    data object Locked : WatchEpisodeRequest

    data class Failed(
        val reason: WatchEpisodesUnavailableReason,
    ) : WatchEpisodeRequest

    data object Started : WatchEpisodeRequest
}
