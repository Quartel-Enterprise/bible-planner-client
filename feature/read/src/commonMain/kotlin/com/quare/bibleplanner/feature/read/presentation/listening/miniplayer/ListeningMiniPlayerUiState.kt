package com.quare.bibleplanner.feature.read.presentation.listening.miniplayer

import com.quare.bibleplanner.feature.read.presentation.listening.model.ListeningPlayerUiModel

data class ListeningMiniPlayerUiState(
    // Why: null while nothing plays or listening is switched off, which hides the mini player.
    val player: ListeningPlayerUiModel?,
)
