package com.quare.bibleplanner.feature.read.presentation.listening.miniplayer

import com.quare.bibleplanner.feature.read.presentation.listening.model.ListeningPlayerUiModel

data class ListeningMiniPlayerUiState(
    // Why: null while nothing plays, listening is switched off or a reader shows its own, which hides the mini player.
    val player: ListeningPlayerUiModel?,
)
