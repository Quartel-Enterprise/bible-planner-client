package com.quare.bibleplanner.feature.episodes.presentation.model

// Why: a download started from the player that failed, said on the player, which may be open with no series beneath it.
sealed interface EpisodePlayerUiAction {
    data class ShowDownloadFailure(
        val isNoStorage: Boolean,
    ) : EpisodePlayerUiAction
}
