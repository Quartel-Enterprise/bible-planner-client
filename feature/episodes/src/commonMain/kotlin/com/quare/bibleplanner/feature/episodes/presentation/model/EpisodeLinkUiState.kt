package com.quare.bibleplanner.feature.episodes.presentation.model

import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause

/*
 * Why: Unavailable for a book or episode that doesn't exist or isn't published; Failed when the series couldn't load
 * (offline), which a retry asks for again, so an outage never reads as a missing episode; Locked for a Pro episode the person
 * can't play, with the book's free introduction to offer instead when it has one; Opened once its player is on the
 * back stack, after which the link has nothing left to show.
 */
sealed interface EpisodeLinkUiState {
    data object Loading : EpisodeLinkUiState

    data object Unavailable : EpisodeLinkUiState

    // Why: App Check refusing the app needs its own message, since checking the connection won't help.
    data class Failed(
        val isAppCheckRejected: Boolean,
        val cause: ConnectionFailureCause?,
    ) : EpisodeLinkUiState

    data class Locked(
        val bookName: String,
        val episodeNumber: Int,
        val title: String,
        val introEpisodeNumber: Int?,
    ) : EpisodeLinkUiState

    data object Opened : EpisodeLinkUiState
}
