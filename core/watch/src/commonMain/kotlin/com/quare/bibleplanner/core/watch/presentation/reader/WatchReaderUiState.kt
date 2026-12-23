package com.quare.bibleplanner.core.watch.presentation.reader

import com.quare.bibleplanner.core.model.plan.PassageModel

sealed interface WatchReaderUiState {
    data object Loading : WatchReaderUiState

    data class Loaded(
        val passage: PassageModel,
        val versionId: String,
        val position: Int,
        val totalPassages: Int,
        val nextPassage: PassageModel?,
        val content: WatchReaderContent,
    ) : WatchReaderUiState
}
