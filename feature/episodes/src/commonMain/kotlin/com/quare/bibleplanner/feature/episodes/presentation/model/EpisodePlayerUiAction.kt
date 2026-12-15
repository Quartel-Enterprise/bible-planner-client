package com.quare.bibleplanner.feature.episodes.presentation.model

// Why: a failed download of the player's book, said on the player, which may be open with no series beneath it.
sealed interface EpisodePlayerUiAction {
    data class ShowDownloadFailure(
        val isNoStorage: Boolean,
    ) : EpisodePlayerUiAction
}
