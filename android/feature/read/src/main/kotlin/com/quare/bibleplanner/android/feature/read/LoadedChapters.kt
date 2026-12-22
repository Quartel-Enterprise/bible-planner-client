package com.quare.bibleplanner.android.feature.read

import com.quare.bibleplanner.feature.read.presentation.model.ReadChapterUiModel
import com.quare.bibleplanner.feature.read.presentation.model.ReadContentUiState
import com.quare.bibleplanner.feature.read.presentation.model.ReadUiState

internal val ReadUiState.loadedChapters: List<ReadChapterUiModel>
    get() = (content as? ReadContentUiState.Success)?.chapters.orEmpty()

internal fun ReadUiState.hasSelection(): Boolean =
    phraseSelection != null || loadedChapters.any { chapter -> chapter.verses.any { it.isSelected } }
